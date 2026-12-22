package app.ledgedroid.core

import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** One of quick add's prompts, in order: date, payee, then account and amount for each posting, then confirm. */
sealed interface QuickStep {
    data object Date : QuickStep
    data object Payee : QuickStep
    data class Account(val index: Int) : QuickStep
    data class Amount(val index: Int) : QuickStep
    data object Confirm : QuickStep
}

/** A suggestion at a prompt. [value] goes in the field; choosing a [template] fills in the rest. */
data class QuickCompletion(val value: String, val template: Template? = null)

/** Defaults picked out of shared text (see [ShareParse]): they become the first prompts' defaults. */
data class QuickHints(
    val date: LocalDate? = null,
    val payee: String? = null,
    val account: String? = null,
    /** The first amount, with its currency, eg $4.50. */
    val amount: String? = null,
    /** The second account (where the money came from or went), eg assets:bank. */
    val account2: String? = null,
)

/** What a prompt asks, what Enter on an empty answer gives ([default]), and a hint about what else works. */
data class QuickPrompt(
    val label: String,
    val default: String?,
    val hint: String,
    /** Leave the default as a hint even when defaults are filled in as text (Intelligent mode's followed amounts). */
    val hintOnly: Boolean = false,
)

/**
 * Where quick add is: the transaction so far, the prompt, the [template] chosen (its values are the
 * prompts' defaults), the answers given so far ([log], to show above the prompt), and the state before the
 * last answer, to go back to.
 */
data class QuickAddState(
    val draft: TransactionDraft,
    val step: QuickStep = QuickStep.Date,
    val template: Template? = null,
    val log: List<Pair<String, String>> = emptyList(),
    val previous: QuickAddState? = null,
    val hints: QuickHints = QuickHints(),
    /** The answer given at [previous]'s prompt that led here, as typed, to put back after an edit. */
    val input: QuickAnswer? = null,
    /** Intelligent mode: the earlier transaction being followed (see [Intelligent.similar]), if any. */
    val reference: Transaction? = null,
) {
    /** The postings answered so far. */
    val entered: Int
        get() = when (val s = step) {
            is QuickStep.Account -> s.index
            is QuickStep.Amount -> s.index + 1
            QuickStep.Confirm -> draft.postings.size
            else -> 0
        }
}

/** An answer as given: the text typed (empty for the default) and the suggestion picked, if one was. */
data class QuickAnswer(val text: String, val chosen: QuickCompletion? = null)

/**
 * Going back to an earlier answer to change it: [state] is that answer's prompt, [answer] what was given
 * there, and [later] the answers after it, to put back once it's changed (see [QuickAdd.replay]).
 */
data class QuickRewind(val state: QuickAddState, val answer: QuickAnswer, val later: List<QuickAnswer>)

/**
 * The later answers put back after an edit: [state] where it got to. If one no longer fits, [stopped] is
 * it (its prompt is [state]'s), with the [problem] and the answers after it in [later].
 */
data class QuickReplay(
    val state: QuickAddState,
    val stopped: QuickAnswer? = null,
    val problem: String? = null,
    val later: List<QuickAnswer> = emptyList(),
)

sealed interface QuickResult {
    data class Next(val state: QuickAddState) : QuickResult
    data class Problem(val message: String) : QuickResult

    /** The transaction is confirmed: add it. */
    data class Done(val draft: TransactionDraft) : QuickResult
}

/**
 * Adding a transaction one prompt at a time, like hledger add: Date, Payee (or a template), then Account
 * and Amount for each posting, then a last look before adding it.
 *
 *  - Enter on an empty answer takes the prompt's default: today's date, a template's values, and for
 *    the second and later amounts whatever balances the transaction, as hledger add does.
 *  - Dates: 2026-11-02, 2026/11/02, 11-02 (this year), 2 (this month), today, yesterday, tomorrow, or a
 *    number of days back or ahead like -3 or +1.
 *  - Payee: "payee | note" adds a note. Choosing a template (among the suggestions) fills in the rest,
 *    which then comes up as each prompt's default.
 *  - Amounts: 4.50, $4.50, 4.50 EUR, -$4.50, or a sum like 12.50+3.20. Without a currency, the posting
 *    gets the template's, the one before's, or the journal's usual one.
 *  - Account: an empty answer (with no default) after two postings, or ".", finishes the postings, if
 *    they balance.
 */
class QuickAdd(
    private val styles: Styles,
    private val suggestions: EntrySuggestions? = null,
    private val templates: List<Template> = emptyList(),
    private val today: LocalDate = LocalDate.now(),
    private val declaredPayeesOnly: Boolean = false,
    /** The journal, for Intelligent mode's similar transactions, descriptions and duplicates. */
    private val journal: Journal? = null,
    /** Intelligent mode (see [Intelligent]): suggestions and defaults like hledger-iadd's. */
    val intelligent: Boolean = false,
    /** Write amounts with the commodity's usual decimals, $5 as $5.00 (the ".00" setting); off, as they come. */
    private val padDecimals: Boolean = true,
    /** Intelligent: loose account matching (e:f:c), the costly part, can be turned off for slower phones. */
    private val fuzzy: Boolean = true,
    /** Intelligent: look for a duplicate in the journal before adding, which reads every transaction. */
    private val checkDuplicates: Boolean = true,
    /** Intelligent: the followed transaction's amounts stay hints, not filled in as text (Enter still takes one). */
    private val followedAmountsAsHints: Boolean = false,
) {
    private val smart get() = intelligent && journal != null
    private val defaultCommodity get() = suggestions?.defaultCommodity.orEmpty()

    fun start(date: LocalDate = today, hints: QuickHints = QuickHints()) =
        QuickAddState(TransactionDraft(hints.date ?: date, postings = emptyList()), hints = hints)

    /**
     * Start with [template] already chosen, dated [date]: as if the date and the template had been
     * answered, so the first prompt is the template's first account, and Back still goes to the payee
     * and the date.
     */
    fun startWith(template: Template, date: LocalDate = today, hints: QuickHints = QuickHints()): QuickAddState {
        val d = hints.date ?: date
        val dated = (submit(start(d, hints), d.toString()) as QuickResult.Next).state
        val s = (submit(dated, template.name, QuickCompletion(template.name, template)) as QuickResult.Next).state
        // What was captured from shared text wins over the template's; the template's is the fallback.
        val draft = captured(s.draft, hints)
        if (draft == s.draft) return s
        return s.copy(
            draft = draft,
            log = s.log.dropLast(1) + ("Template" to markOf(draft.status) + (if (draft.code.isNotBlank()) "(${draft.code}) " else "") +
                    "${template.name}: ${draft.description.ifEmpty { "no payee" }}"),
        )
    }

    /**
     * [draft] (from a template) with what [hints] captured put over it: the payee and what comes with it in
     * the payee's default (status, code, note, comment), each only where something was captured.
     */
    private fun captured(draft: TransactionDraft, hints: QuickHints): TransactionDraft {
        val text = hints.payee ?: return draft
        val (status, afterStatus) = splitStatus(text)
        val (code, afterCode) = splitCode(afterStatus)
        val (described, comment) = Intelligent.splitComment(afterCode)
        val payee = described.substringBefore('|').trim()
        val note = if ('|' in described) described.substringAfter('|').trim() else ""
        return draft.copy(
            payee = payee.ifEmpty { draft.payee },
            note = note.ifEmpty { draft.note },
            comment = comment.ifEmpty { draft.comment },
            status = status ?: draft.status,
            code = code ?: draft.code,
        )
    }

    fun prompt(s: QuickAddState): QuickPrompt = when (val step = s.step) {
        QuickStep.Date -> QuickPrompt("Date", s.draft.date.toString(), "eg 11-02, yesterday or -2")
        QuickStep.Payee -> QuickPrompt(
            "Payee",
            s.hints.payee,
            (if (templates.isEmpty()) "payee | note adds a note" else "Tab for payees and templates; payee | note adds a note") +
                    "; * or ! first marks it cleared or pending, (code) adds a reference; ; comment adds a comment",
        )
        is QuickStep.Account -> {
            val entered = s.draft.postings.take(step.index)
            val balanced = smart && Intelligent.balanced(entered)
            QuickPrompt(
                "Account ${step.index + 1}",
                // A captured account wins over the template's, as the captured amount does.
                s.hints.account?.takeIf { step.index == 0 }
                    ?: s.hints.account2?.takeIf { step.index == 1 }
                    ?: templatePosting(s, step.index)?.account?.takeIf { it.isNotBlank() }
                    // Intelligent: the similar transaction's next account, until it all balances.
                    ?: s.reference?.takeIf { smart && !balanced }?.let { Intelligent.nextAccount(it, entered) }
                        // Not an account that's not to be suggested: no default then.
                        ?.takeIf { suggestions?.isSuggested(it) != false },
                when {
                    balanced -> "It balances: Enter adds it, or add another account"
                    step.index >= 2 -> "Enter with nothing, or ., to finish"
                    else -> "Tab for accounts"
                } + "; account ; comment adds a comment",
            )
        }
        is QuickStep.Amount -> {
            val (default, followed) = defaultAmountFrom(s, step.index)
            QuickPrompt(
                "Amount ${step.index + 1}",
                default,
                (if (step.index == 0) "eg 4.50, \$4.50 or 4.50 EUR" else "Enter for the amount that balances") +
                    "; then @ price, = balance, ; comment if wanted",
                hintOnly = followed && followedAmountsAsHints,
            )
        }
        QuickStep.Confirm -> QuickPrompt("Add this?", "yes", "Enter adds it")
    }

    /** Suggestions for what's typed at the current prompt, best first. */
    fun completions(s: QuickAddState, text: String, limit: Int = 8): List<QuickCompletion> = when (s.step) {
        QuickStep.Date -> listOf(today, today.minusDays(1), today.minusDays(2))
            .map { it.toString() }.filter { it.startsWith(text.trim()) && it != text.trim() }.map { QuickCompletion(it) }
        QuickStep.Payee -> payeeCompletions(text.trim(), limit)
        is QuickStep.Account ->
            if (smart) suggestions?.accountsMatching(text, limit, intelligent = true, fuzzy = fuzzy).orEmpty().map { QuickCompletion(it) }
            else suggestions?.accountsMatching(text, limit).orEmpty().map { QuickCompletion(it) }
        else -> emptyList()
    }

    /** Templates first (the first few when nothing's typed), then payees; a typed status mark (* or !) is kept. */
    private fun payeeCompletions(typed: String, limit: Int): List<QuickCompletion> {
        val (status, afterStatus) = splitStatus(typed)
        val (code, t) = splitCode(afterStatus)
        // What came before the payee (status mark, code) stays in front of each suggestion.
        val prefix = markOf(status) + (code?.let { "($it) " } ?: "")
        return payeeCompletionsOf(t, limit).map { c -> if (prefix.isEmpty()) c else c.copy(value = prefix + c.value) }
    }

    private fun payeeCompletionsOf(t: String, limit: Int): List<QuickCompletion> {
        val fromTemplates = if (t.isEmpty()) templates.take(3) else templatesMatching(templates, t, 3)
        // Intelligent: whole descriptions, most used first, every word typed in them (as iadd).
        val payees = if (smart) smartPayees.asSequence().filter { it != t && Intelligent.matches(t, it, fuzzy = false) }.take(limit).toList()
        else suggestions?.payeesMatching(t, limit, declaredOnly = declaredPayeesOnly).orEmpty()
        return (fromTemplates.map { QuickCompletion(it.name, it) } + payees.map { QuickCompletion(it) }).take(limit)
    }

    /** Answer the current prompt with [text], or with [chosen] if that's the suggestion picked. */
    fun submit(s: QuickAddState, text: String, chosen: QuickCompletion? = null): QuickResult =
        when (val r = answer(s, text, chosen)) {
            is QuickResult.Next -> QuickResult.Next(r.state.copy(input = QuickAnswer(text, chosen)))
            else -> r
        }

    /**
     * Go back to the answer shown as line [logIndex] of [s]'s answers, to change it: its prompt, what was
     * given, and the answers after it. Null if there's no such line.
     */
    fun rewind(s: QuickAddState, logIndex: Int): QuickRewind? {
        // The states, newest first; an answer is the step from a state's previous to it that added a line.
        val chain = generateSequence(s) { it.previous }.toList()
        val answered = chain.filter { it.previous != null && it.input != null }.asReversed() // oldest first
        val lineStep = answered.firstOrNull { st -> st.log.size == logIndex + 1 && st.previous!!.log.size == logIndex }
            ?: return null
        val later = answered.dropWhile { it !== lineStep }.drop(1).map { it.input!! }
        return QuickRewind(lineStep.previous!!, lineStep.input!!, later)
    }

    /** Put [answers] back, one after another, from [s], stopping at the first that no longer fits. */
    fun replay(s: QuickAddState, answers: List<QuickAnswer>): QuickReplay {
        var state = s
        for ((i, a) in answers.withIndex()) {
            // A suggestion picked before may not be on offer now (eg after another template): use its text.
            val chosen = a.chosen?.takeIf { c -> completions(state, a.text, 50).any { it == c } }
            when (val r = submit(state, a.text, chosen)) {
                is QuickResult.Next -> state = r.state
                is QuickResult.Problem -> return QuickReplay(state, a, r.message, answers.drop(i + 1))
                is QuickResult.Done -> return QuickReplay(state)
            }
        }
        return QuickReplay(state)
    }

    private fun answer(s: QuickAddState, text: String, chosen: QuickCompletion?): QuickResult {
        val answer = text.trim()
        val p = prompt(s)
        val given = answer.ifEmpty { p.default.orEmpty() }
        return when (val step = s.step) {
            QuickStep.Date -> {
                val date = parseDate(given, today) ?: return QuickResult.Problem("Not a date I can read, like 2026-11-02 or yesterday")
                next(s, s.copy(draft = s.draft.copy(date = date), step = QuickStep.Payee), "Date" to date.toString())
            }

            QuickStep.Payee -> {
                // * or ! first marks it cleared or pending, and a code in brackets can follow, as in the journal:
                // "* (A1B2C3) Corner Cafe".
                val (status, afterStatus) = splitStatus(given)
                val (code, unmarked) = splitCode(afterStatus)
                val template = chosen?.template?.takeIf { chosen.value == answer }
                if (template != null) {
                    val draft = template.draft.copy(date = s.draft.date)
                        .let { d -> if (status != null) d.copy(status = status) else d }
                        .let { d -> if (code != null) d.copy(code = code) else d }
                    return next(
                        s, s.copy(draft = draft.copy(postings = emptyList()), step = QuickStep.Account(0), template = template),
                        "Template" to markOf(draft.status) + "${template.name}: ${draft.description.ifEmpty { "no payee" }}",
                    )
                }
                val (text, comment) = Intelligent.splitComment(unmarked)
                val payee = text.substringBefore('|').trim()
                val note = if ('|' in text) text.substringAfter('|').trim() else ""
                val draft = s.draft.copy(payee = payee, note = note, comment = comment.ifEmpty { s.draft.comment }, status = status ?: s.draft.status,
                    code = code ?: s.draft.code)
                if (draft.code.contains(')')) return QuickResult.Problem("The code can't contain )")
                Entry.check(draft.copy(postings = listOf(DraftPosting("a", "0"), DraftPosting("b", "0"))), styles)
                    .errors.firstOrNull { it.startsWith("The payee") || it.startsWith("The note") }
                    ?.let { return QuickResult.Problem(it) }
                // Intelligent: the transaction to follow, for the accounts and amounts that come next.
                val reference = if (smart) Intelligent.similar(journal!!, draft.description) else null
                next(s, s.copy(draft = draft, step = QuickStep.Account(0), reference = reference),
                    "Payee" to markOf(draft.status) + (if (draft.code.isNotBlank()) "(${draft.code}) " else "") + draft.description.ifEmpty { "(none)" } +
                            (if (comment.isNotEmpty()) " ; $comment" else ""))
            }

            is QuickStep.Account -> {
                val i = step.index
                val finish = answer == "." || (given.isEmpty() && i >= 2)
                if (finish) {
                    if (i < 2) return QuickResult.Problem("A transaction needs at least two accounts")
                    val draft = s.draft.copy(postings = s.draft.postings.take(i))
                    Entry.check(draft, styles).firstProblem?.let { return QuickResult.Problem(it) }
                    return next(s, s.copy(draft = draft, step = QuickStep.Confirm), "" to "")
                }
                val (typedAccount, comment) = Intelligent.splitComment(given)
                // A nickname becomes its account (only full names are written).
                val account = suggestions?.resolveNickname(typedAccount) ?: typedAccount
                if (account.isEmpty()) return QuickResult.Problem("Type an account, or Tab through the suggestions")
                if (account.any { it.isWhitespace() && it != ' ' } || account.contains("  ")) {
                    return QuickResult.Problem("An account can't contain two spaces or a tab")
                }
                val postings = s.draft.postings.take(i) + DraftPosting(account = account, comment = comment)
                next(s, s.copy(draft = s.draft.copy(postings = postings), step = QuickStep.Amount(i)),
                    "Account ${i + 1}" to account + (if (comment.isNotEmpty()) " ; $comment" else ""))
            }

            is QuickStep.Amount -> {
                val i = step.index
                val (typed, comment) = Intelligent.splitComment(given)
                // After the amount, as in the journal: a price (90 EUR @ $1.10, 10 AAPL @@ $1500), then a balance
                // assertion (= $1,234.56).
                val eq = typed.indexOf('=')
                val assertionText = if (eq >= 0) typed.substring(eq).trim() else ""
                val beforeAssertion = if (eq >= 0) typed.substring(0, eq).trim() else typed
                val at = beforeAssertion.indexOf('@')
                val amountText = if (at >= 0) beforeAssertion.substring(0, at).trim() else beforeAssertion
                val costText = if (at >= 0) beforeAssertion.substring(at).trim() else ""
                if (assertionText.isNotEmpty()) Entry.parseAssertion(assertionText).second?.let { return QuickResult.Problem(it) }
                if (amountText.isEmpty()) return QuickResult.Problem("Type an amount, like 4.50")
                if (costText.isNotEmpty()) Entry.parseCost(costText).second?.let { return QuickResult.Problem(it) }
                val (amount, commodity) = splitAmount(amountText)
                    ?: return QuickResult.Problem("Put the currency before or after the number, not both")
                if (Entry.parseAmount(amount) == null) {
                    return QuickResult.Problem(if (Entry.isExpression(amount)) "Not a sum this can work out, like 12.50+3.20" else "Not a number")
                }
                val c = commodity ?: currencyFor(s, i)
                if (costText.isNotEmpty() && Entry.parseCost(costText).first?.commodity == c) {
                    return QuickResult.Problem("The price is in the same currency as the amount")
                }
                val posting = s.draft.postings[i]
                val postings = s.draft.postings.take(i) +
                        posting.copy(amount = amount, commodity = c, comment = comment.ifEmpty { posting.comment }, cost = costText,
                            assertion = assertionText)
                next(s, s.copy(draft = s.draft.copy(postings = postings), step = QuickStep.Account(i + 1)),
                    "Amount ${i + 1}" to show(amount, c) + (if (costText.isNotEmpty()) " $costText" else "") +
                            (if (assertionText.isNotEmpty()) " $assertionText" else "") + (if (comment.isNotEmpty()) " ; $comment" else ""))
            }

            QuickStep.Confirm -> when (answer.lowercase()) {
                "", "y", "yes" -> QuickResult.Done(s.draft)
                "n", "no" -> QuickResult.Next(back(s) ?: s)
                else -> QuickResult.Problem("Enter adds it; Back changes it")
            }
        }
    }

    private val descriptionsByUse: List<String> by lazy { journal?.let { Intelligent.descriptions(it) }.orEmpty() }

    /**
     * Intelligent mode's payee suggestions: whole descriptions, most used first (only those with a declared
     * payee, with Declared payees only), then the declared payees not used in a transaction yet.
     */
    private val smartPayees: List<String> by lazy {
        val declared = journal?.declaredPayees.orEmpty()
        val declaredSet = declared.toHashSet()
        val used = if (declaredPayeesOnly) descriptionsByUse.filter { Payees.of(it) in declaredSet } else descriptionsByUse
        val usedPayees = descriptionsByUse.map { Payees.of(it) }.toHashSet()
        used + declared.filter { it !in usedPayees }
    }

    /**
     * The one suggestion left for [text] at a payee or account prompt, for Enter to take (Settings › Enter
     * takes the only suggestion), or null: when nothing's typed, when there are none or several, and when
     * [text] is already a whole payee, description, template name or account, which Enter keeps as typed.
     */
    fun soleCompletion(s: QuickAddState, text: String): QuickCompletion? {
        val t = text.trim()
        if (t.isEmpty() || (s.step != QuickStep.Payee && s.step !is QuickStep.Account)) return null
        val exact = when (s.step) {
            QuickStep.Payee -> splitCode(splitStatus(t).second).second.let { p ->
                templates.any { it.name == p } || suggestions?.isKnownPayee(p) == true || (smart && p in descriptionsByUse)
            }
            else -> suggestions?.isKnownAccount(t) == true
        }
        if (exact) return null
        return completions(s, t, limit = 2).singleOrNull()
    }

    /** What a sum typed at an amount prompt comes to, eg "= \$15.70" for 12.50+3.20; null otherwise. */
    fun amountPreview(s: QuickAddState, text: String): String? {
        val i = (s.step as? QuickStep.Amount)?.index ?: return null
        val t = Intelligent.splitComment(text).first.substringBefore('=').substringBefore('@').trim()
        val (amount, commodity) = splitAmount(t) ?: return null
        if (!Entry.isExpression(amount)) return null
        val q = Entry.parseAmount(amount) ?: return null
        val c = commodity ?: currencyFor(s, i)
        return "= " + show(number(q, c), c)
    }

    /** Intelligent: a transaction already in the journal just like the one about to be added, if any. */
    fun duplicate(s: QuickAddState): Transaction? =
        if (smart && checkDuplicates && s.step == QuickStep.Confirm) Intelligent.duplicateOf(journal!!, s.draft, styles) else null

    /**
     * A number for a default amount, as the ".00" setting says: the commodity's usual decimals ($5.00, $1.20),
     * except that without [padDecimals] a whole amount (with no decimals: $5) stays whole.
     */
    private fun number(q: BigDecimal, commodity: String): String {
        val st = styles.styleFor(commodity)
        if (padDecimals || q.scale() > 0) return Entry.amountInput(q, st)
        return (if (q.scale() < 0) q.setScale(0) else q).toPlainString()
    }

    /** The state before the last answer, or null at the first prompt. */
    fun back(s: QuickAddState): QuickAddState? = s.previous

    private fun next(from: QuickAddState, to: QuickAddState, line: Pair<String, String>) =
        QuickResult.Next(to.copy(log = if (line.first.isEmpty()) from.log else from.log + line, previous = from))

    private fun templatePosting(s: QuickAddState, i: Int): DraftPosting? = s.template?.draft?.postings?.getOrNull(i)

    /** The template's amount for posting [i], or else (from the second on) what balances the ones before. */
    /** The default for amount [i], and whether it's the followed transaction's (Intelligent mode). */
    private fun defaultAmountFrom(s: QuickAddState, i: Int): Pair<String?, Boolean> {
        followedAmount(s, i)?.let { return it to true }
        return otherDefaultAmount(s, i) to false
    }

    /** The followed transaction's amount for amount [i], if that's what the default is. */
    private fun followedAmount(s: QuickAddState, i: Int): String? {
        // A shared amount or a template's comes first.
        if (i == 0 && s.hints.amount != null) return null
        if (templatePosting(s, i)?.amount?.isNotBlank() == true) return null
        val ref = s.reference ?: return null
        if (!smart) return null
        val entered = s.draft.postings.take(i)
        val account = s.draft.postings.getOrNull(i)?.account ?: return null
        if (!(Intelligent.balanced(entered) || Intelligent.follows(ref, entered))) return null
        return Intelligent.amountFor(ref, account)?.let { (q, c) ->
            // With its price, if it had one.
            val price = Intelligent.costFor(ref, account)?.let { " " + Entry.costText(it, styles, padDecimals) }.orEmpty()
            show(number(q, c), c) + price
        }
    }

    private fun otherDefaultAmount(s: QuickAddState, i: Int): String? {
        // A shared amount wins over a template's: it's what was actually spent.
        if (i == 0) s.hints.amount?.let { return it }
        templatePosting(s, i)?.takeIf { it.amount.isNotBlank() }?.let { return show(it.amount, it.commodity) }
        // (Intelligent mode's followed amount comes before this: see followedAmount.) Otherwise what balances.
        if (i == 0) return null
        val sums = LinkedHashMap<String, BigDecimal>()
        for (p in s.draft.postings.take(i)) {
            val q = Entry.parseAmount(p.amount) ?: return null
            // At cost when there's a price, as hledger balances it.
            val (bc, bq) = Amount(p.commodity.trim(), q, Entry.parseCost(p.cost).first.takeIf { p.cost.isNotBlank() }).balancingValue()
            sums.merge(bc, bq, BigDecimal::add)
        }
        val left = sums.filterValues { it.signum() != 0 }
        if (left.size != 1) return null
        val (c, q) = left.entries.single()
        return show(number(q.negate(), c), c)
    }

    private fun currencyFor(s: QuickAddState, i: Int): String =
        templatePosting(s, i)?.commodity?.takeIf { it.isNotBlank() }
            ?: s.draft.postings.take(i).lastOrNull { it.commodity.isNotBlank() }?.commodity
            ?: defaultCommodity

    /** An amount as it's shown at the prompt and in the answers: $4.50, $-4.50, or 4.50 EUR. */
    private fun show(amount: String, commodity: String): String {
        val c = commodity.trim()
        if (c.isEmpty()) return amount
        // Like the journal writes it: $-4.50 with the symbol on the left, -4.50 EUR on the right.
        return if (styles.styleFor(c).side == Side.LEFT) "$c$amount" else "$amount $c"
    }

    companion object {
        /**
         * A typed amount split into the number (or sum) and the currency before or after it, if any:
         * "$4.50" → ("4.50", "$"), "-$4.50" → ("-4.50", "$"), "4.50 EUR" → ("4.50", "EUR"), "12+3" →
         * ("12+3", null). Null when there's a currency both before and after.
         */
        fun splitAmount(text: String): Pair<String, String?>? {
            var s = text.trim()
            var negative = false
            if (s.length > 1 && (s[0] == '-' || s[0] == '\u2212') && !s[1].isDigit() && s[1] != '.' && s[1] != ',' && s[1] != '(') {
                negative = true
                s = s.substring(1).trimStart()
            }
            fun isNumberChar(c: Char) = c.isDigit() || c in "+-\u2212*/×÷.,() "
            val before = s.takeWhile { !isNumberChar(it) }
            s = s.drop(before.length).trimStart()
            val after = s.takeLastWhile { !isNumberChar(it) }
            s = s.dropLast(after.length).trim()
            if (before.isNotBlank() && after.isNotBlank()) return null
            val commodity = before.trim().ifEmpty { after.trim() }.ifEmpty { null }
            return (if (negative) "-$s" else s) to commodity
        }

        /**
         * A status mark at the start of a payee answer, as hledger writes it: "* Corner Cafe" is cleared,
         * "! Corner Cafe" pending. Returns the status (null if there's no mark) and the rest.
         */
        fun splitStatus(text: String): Pair<Status?, String> {
            val t = text.trimStart()
            val status = when {
                t.startsWith("*") -> Status.CLEARED
                t.startsWith("!") -> Status.PENDING
                else -> return null to text.trim()
            }
            return status to t.substring(1).trim()
        }

        /**
         * A code in brackets at the start (after any status mark), as hledger writes it: "(A1B2C3) Corner Cafe".
         * Returns the code (null if there's none) and the rest.
         */
        fun splitCode(text: String): Pair<String?, String> {
            val t = text.trimStart()
            if (!t.startsWith("(")) return null to text.trim()
            val close = t.indexOf(')')
            if (close < 0) return null to text.trim()
            return t.substring(1, close).trim() to t.substring(close + 1).trim()
        }

        /** "* " or "! " for a status, as shown before the payee; "" for unmarked. */
        fun markOf(status: Status?): String = when (status) {
            Status.CLEARED -> "* "
            Status.PENDING -> "! "
            else -> ""
        }

        /**
         * A typed date: 2026-11-02 or 2026/11/02 (or with dots), 11-02 (this year), 2 (this month), today,
         * yesterday, tomorrow, or a number of days back or ahead: -3, +1. Null if it isn't one of these.
         */
        fun parseDate(text: String, today: LocalDate): LocalDate? {
            val t = text.trim().lowercase()
            when (t) {
                "", "today", "t" -> return today
                "yesterday", "y" -> return today.minusDays(1)
                "tomorrow" -> return today.plusDays(1)
            }
            Regex("^([+-])(\\d{1,4})$").find(t)?.let { m ->
                val n = m.groupValues[2].toLong()
                return if (m.groupValues[1] == "-") today.minusDays(n) else today.plusDays(n)
            }
            val parts = t.split('-', '/', '.')
            if (parts.any { p -> p.isEmpty() || p.any { !it.isDigit() } }) return null
            return try {
                when (parts.size) {
                    3 -> LocalDate.of(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
                    2 -> LocalDate.of(today.year, parts[0].toInt(), parts[1].toInt())
                    1 -> if (parts[0].length <= 2) today.withDayOfMonth(parts[0].toInt()) else null
                    else -> null
                }
            } catch (e: java.time.DateTimeException) {
                null
            } catch (e: DateTimeParseException) {
                null
            } catch (e: NumberFormatException) {
                null
            }
        }
    }
}
