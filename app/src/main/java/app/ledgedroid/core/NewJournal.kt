package app.ledgedroid.core

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Currency
import java.util.Locale

/** The groups a new journal's accounts are listed in, each with the type its accounts are declared with. */
enum class StarterGroup(val label: String, val prefix: String, val type: AccountType) {
    HAVE("What you have", "assets", AccountType.ASSET),
    OWE("What you owe", "liabilities", AccountType.LIABILITY),
    EARN("What you earn", "income", AccountType.REVENUE),
    SPEND("What you spend", "expenses", AccountType.EXPENSE),
    BALANCING("For starting balances", "equity", AccountType.EQUITY),
}

/** An account offered for a new journal: whether it's [on], and the [extra] set it came with, if any. */
data class StarterAccount(
    val name: String,
    val group: StarterGroup,
    val on: Boolean = true,
    val extra: String? = null,
    /** Money you can spend right away (bank, cash): declared as hledger's cash type, for cash flow reports. */
    val cash: Boolean = false,
    /** What's in it to start with, as typed (for what's owed, how much is owed); empty to leave it out. */
    val balance: String = "",
) {
    val type: AccountType get() = if (cash) AccountType.CASH else group.type
}

/** What's been chosen for a new journal so far. */
data class NewJournalDraft(
    /** A symbol or code: $, €, EUR. */
    val currency: String,
    val style: AmountStyle,
    val accounts: List<StarterAccount>,
    /** The day the opening balances are for; null for today. */
    val openingDate: LocalDate? = null,
)

/**
 * Making a journal for someone who doesn't have one: its currency, and accounts to start with. The result is plain
 * hledger: a commodity directive and account directives with their types.
 */
object NewJournal {
    const val FILE_NAME = "main.journal"

    private fun have(name: String, cash: Boolean = false) = StarterAccount(name, StarterGroup.HAVE, cash = cash)
    private fun owe(name: String) = StarterAccount(name, StarterGroup.OWE)
    private fun earn(name: String) = StarterAccount(name, StarterGroup.EARN)
    private fun spend(name: String) = StarterAccount(name, StarterGroup.SPEND)

    /** What everyone starts with: few enough to take in, each easy to leave out or rename. */
    val COMMON: List<StarterAccount> = listOf(
        have("assets:bank:checking", cash = true), have("assets:bank:savings", cash = true), have("assets:cash", cash = true),
        owe("liabilities:credit card"),
        earn("income:salary"), earn("income:interest"), earn("income:other"),
        spend("expenses:food:groceries"), spend("expenses:food:eating out"), spend("expenses:housing"), spend("expenses:utilities"),
        spend("expenses:transport"), spend("expenses:health"), spend("expenses:personal"), spend("expenses:entertainment"),
        spend("expenses:fees"), spend("expenses:other"),
        StarterAccount("equity:opening balances", StarterGroup.BALANCING),
    )

    /** Sets to add with one tap, for those they fit. */
    val EXTRAS: Map<String, List<StarterAccount>> = linkedMapOf(
        "Car" to listOf(spend("expenses:car:fuel"), spend("expenses:car:insurance"), spend("expenses:car:repairs")),
        "Children" to listOf(spend("expenses:children:childcare"), spend("expenses:children:school"), spend("expenses:children:activities")),
        "Pets" to listOf(spend("expenses:pets:food"), spend("expenses:pets:vet")),
        "Travel" to listOf(spend("expenses:travel:transport"), spend("expenses:travel:lodging"), spend("expenses:travel:other")),
        "Subscriptions" to listOf(spend("expenses:subscriptions")),
        "Loan or mortgage" to listOf(owe("liabilities:loan"), spend("expenses:loan interest")),
        "Investments" to listOf(have("assets:investments"), earn("income:dividends"), earn("income:capital gains")),
        "Freelance" to listOf(have("assets:owed to me"), owe("liabilities:tax owed"), earn("income:freelance"), spend("expenses:business"), spend("expenses:taxes")),
        "Student" to listOf(owe("liabilities:student loan"), earn("income:grants"), spend("expenses:education:tuition"), spend("expenses:education:books")),
    ).mapValues { (set, accounts) -> accounts.map { it.copy(extra = set) } }

    /** Currencies to offer besides the phone's own. */
    val CURRENCIES = listOf("$", "€", "£", "₹", "¥", "EUR", "USD", "GBP", "CHF")

    /** Start with the currency and way of writing amounts of [locale], and the common accounts. */
    fun start(locale: Locale): NewJournalDraft {
        val (symbol, style) = guess(locale)
        return NewJournalDraft(symbol, style, COMMON)
    }

    private val WESTERN = listOf(3)
    private val INDIAN = listOf(3, 2)
    private fun left(decimal: Char, group: Char, sizes: List<Int> = WESTERN) = AmountStyle(Side.LEFT, false, decimal, group, sizes, 2)
    private fun right(decimal: Char, group: Char) = AmountStyle(Side.RIGHT, true, decimal, group, WESTERN, 2)
    private val US_DOLLAR = "$" to left('.', ',')

    /** The currency and amounts of [locale], or US dollars when it doesn't say. */
    private fun guess(locale: Locale): Pair<String, AmountStyle> = runCatching {
        val currency = Currency.getInstance(locale) ?: return@runCatching US_DOLLAR
        val f = NumberFormat.getCurrencyInstance(locale) as? DecimalFormat ?: return@runCatching US_DOLLAR
        val s = f.decimalFormatSymbols
        // A symbol that's easy to type and needs no quotes, else the code (EUR).
        val own = currency.getSymbol(locale)
        val symbol = if (own.isNotBlank() && own.length <= 3 && usable(own) == own && Styles.quoteIfNeeded(own) == own) own else currency.currencyCode
        val onLeft = f.positivePrefix.isNotBlank()
        val group = when (val g = s.groupingSeparator) {
            '.', ',' -> g
            '\'', '\u2019' -> '\''
            else -> ' ' // no-break and narrow spaces: an ordinary one, which can be typed
        }
        val decimal = if (s.decimalSeparator == ',') ',' else '.'
        val style = AmountStyle(
            if (onLeft) Side.LEFT else Side.RIGHT, !onLeft, decimal, if (group == decimal) null else group,
            if (locale.country in setOf("IN", "PK", "BD", "NP", "LK")) INDIAN else WESTERN, currency.defaultFractionDigits.coerceIn(0, 4),
        )
        symbol to spacedForCode(symbol, style)
    }.getOrDefault(US_DOLLAR)

    /** Codes go apart from the number either side (EUR 1,000.00); symbols on the left right against it ($1,000.00). */
    private fun spacedForCode(symbol: String, style: AmountStyle) =
        style.copy(spaced = style.side == Side.RIGHT || symbol.all { it.isLetter() })

    /** Ways to write amounts in [currency], the one chosen first ([current]), then the usual ones, without repeats. */
    fun styles(currency: String, current: AmountStyle): List<AmountStyle> {
        val digits = current.precision
        val usual = listOf(left('.', ','), right('.', ','), right(',', '.'), right(',', ' '), left(',', '.'), right('.', '\''), left('.', ',', INDIAN))
        return (listOf(current) + usual.map { it.copy(precision = digits) }).map { spacedForCode(currency, it) }.distinctBy { sample(currency, it) }
    }

    /** An amount in that style, as the journal's commodity directive has it: $1,000.00, or $1,000. for one with no decimals. */
    fun sample(currency: String, style: AmountStyle): String {
        val whole = if (style.groupSizes == INDIAN) "1${style.groupMark}00${style.groupMark}000" else "1${style.groupMark ?: ""}000"
        val number = whole + style.decimalMark + "0".repeat(style.precision)
        val symbol = Styles.quoteIfNeeded(currency)
        val space = if (style.spaced) " " else ""
        return if (style.side == Side.LEFT) "$symbol$space$number" else "$number$space$symbol"
    }

    /** [sample] as amounts will look, without the bare decimal mark the directive needs when there are no decimals. */
    fun preview(currency: String, style: AmountStyle): String =
        if (style.precision > 0) sample(currency, style) else sample(currency, style).replaceFirst("000" + style.decimalMark, "000")

    /** [currency] as typed, tidied: what a commodity symbol can't have (quotes, ;) taken out. */
    fun usable(currency: String): String = currency.trim().filter { it != '"' && it != ';' && !it.isISOControl() && !it.isDigit() }

    fun withCurrency(d: NewJournalDraft, currency: String): NewJournalDraft {
        val c = usable(currency)
        return d.copy(currency = c, style = spacedForCode(c, d.style))
    }

    /** Add the [extra] set of accounts, or take it away again. */
    fun withExtra(d: NewJournalDraft, extra: String, on: Boolean): NewJournalDraft {
        val without = d.accounts.filter { it.extra != extra }
        val have = without.map { it.name.lowercase() }.toSet()
        val all = if (on) without + EXTRAS[extra].orEmpty().filter { it.name.lowercase() !in have } else without
        return d.copy(accounts = all)
    }

    /** [typed] as a whole account name in [group]: gym is expenses:gym. */
    fun fullName(typed: String, group: StarterGroup): String {
        val t = typed.trim().trim(':').replace(Regex("\\s+"), " ").replace(Regex("\\s*:\\s*"), ":")
        return if (t.isEmpty() || t.startsWith(group.prefix + ":")) t else "${group.prefix}:$t"
    }

    /** What's wrong with the account [typed] in [group], or null; [others] are the rest of the names. */
    fun accountProblem(typed: String, group: StarterGroup, others: Collection<String>): String? {
        val name = fullName(typed, group)
        return when {
            name.isEmpty() || name == group.prefix -> "Type a name, eg ${group.prefix}:something"
            name.any { it in ";\"()[]" } -> "An account name can't have ; \" ( ) [ or ] here"
            name.split(':').any { it.isBlank() } -> "There's an empty part between two :"
            others.any { it.equals(name, ignoreCase = true) } -> "There's already an account $name"
            else -> null
        }
    }

    /** The accounts that can start with a balance: what you have and what you owe. */
    fun withBalances(d: NewJournalDraft): List<StarterAccount> =
        d.accounts.filter { it.on && (it.group == StarterGroup.HAVE || it.group == StarterGroup.OWE) }

    /**
     * An amount as typed, read the way [style] writes them: 1,250 is a thousand and some where , groups digits, and
     * one and a quarter where it's the decimal mark. The other mark is still taken for decimals when it can't be
     * grouping (12.50 where . groups), and the currency may be typed too. Null if it isn't an amount.
     */
    fun amount(typed: String, currency: String, style: AmountStyle): BigDecimal? {
        var t = typed.replace(Styles.quoteIfNeeded(currency), "").replace(currency, "").replace('\u2212', '-').filterNot { it.isWhitespace() || it == '\u00A0' || it == '\'' || it == '\u2019' }
        val negative = t.startsWith("-")
        t = t.removePrefix("-").removePrefix("+")
        if (t.none { it.isDigit() } || t.any { !it.isDigit() && it != '.' && it != ',' }) return null
        val decimal = style.decimalMark
        val other = if (decimal == ',') '.' else ','
        val lastDecimal = t.lastIndexOf(decimal)
        val lastOther = t.lastIndexOf(other)
        val mark: Char? = when {
            // The usual decimal mark, once, and nothing after it but digits.
            lastDecimal > lastOther -> if (t.count { it == decimal } == 1) decimal else return null
            lastOther < 0 -> null
            // The other mark: grouping when it's before whole groups of digits, else someone's decimal mark.
            lastDecimal < 0 && grouped(t, other, style.groupSizes) -> null
            t.count { it == other } == 1 -> other
            else -> return null
        }
        val whole = if (mark == null) t else t.substringBeforeLast(mark)
        val decimals = if (mark == null) "" else t.substringAfterLast(mark)
        val q = (whole.filter { it.isDigit() }.ifEmpty { "0" } + if (decimals.isEmpty()) "" else ".$decimals").toBigDecimalOrNull() ?: return null
        return if (negative) q.negate() else q
    }

    /** Whether [mark] in [t] only separates groups of digits: 1,250 or 1,250,000 (or 1,25,000 for lakhs). */
    private fun grouped(t: String, mark: Char, sizes: List<Int>): Boolean {
        val parts = t.split(mark)
        if (parts.first().length !in 1..3 || parts.last().length != 3) return false
        return parts.drop(1).dropLast(1).all { it.length == 3 || (sizes == INDIAN && it.length == 2) }
    }

    /** [quantity] as amounts look in this journal. */
    fun show(d: NewJournalDraft, quantity: BigDecimal): String =
        Styles(mapOf(d.currency to d.style.copy(precision = maxOf(d.style.precision, quantity.stripTrailingZeros().scale())))).format(d.currency, quantity)

    /** What's wrong with [a]'s balance as typed, or null (it can be left empty). */
    fun balanceProblem(d: NewJournalDraft, a: StarterAccount): String? = when {
        a.balance.isBlank() || amount(a.balance, d.currency, d.style) != null -> null
        else -> "Not an amount, like ${preview(d.currency, d.style)}"
    }

    /** Each account's opening balance, those left empty or at nothing left out: what's owed is negative. */
    fun balances(d: NewJournalDraft): List<Pair<StarterAccount, BigDecimal>> = withBalances(d).mapNotNull { a ->
        val q = amount(a.balance, d.currency, d.style) ?: return@mapNotNull null
        if (q.signum() == 0) null else a to if (a.group == StarterGroup.OWE) q.negate() else q
    }

    /** The opening balances' transaction, or null if there are none. */
    private fun opening(d: NewJournalDraft, against: String, today: LocalDate): TransactionDraft? {
        val balances = balances(d)
        if (balances.isEmpty()) return null
        return TransactionDraft(
            d.openingDate ?: today, payee = "Opening balances",
            postings = balances.map { (a, q) -> DraftPosting(a.name, q.toPlainString(), d.currency) } + DraftPosting(against, "", d.currency),
        )
    }

    /** The journal's text. */
    fun text(d: NewJournalDraft, today: LocalDate): String {
        // Opening balances need an account to come from, whether or not it was ticked.
        val chosen = d.accounts.filter { it.on }
        val from = chosen.firstOrNull { it.group == StarterGroup.BALANCING }
            ?: COMMON.first { it.group == StarterGroup.BALANCING }
        val accounts = if (balances(d).isEmpty() || from in chosen) chosen else chosen + from
        val declared = declarations(d, accounts, today)
        val opening = opening(d, from.name, today) ?: return declared
        // Written as any transaction is, and checked to read back as entered.
        return Entry.append(declared, opening, JournalParser(today).parse(declared).styles, today, AmountLayout.APP_DEFAULT)
    }

    private fun declarations(d: NewJournalDraft, on: List<StarterAccount>, today: LocalDate): String {
        val width = on.maxOfOrNull { it.name.length } ?: 0
        return buildString {
            append("; My journal, started $today with Ledgedroid.\n\n")
            append("; How amounts are written:\n")
            append("commodity ").append(sample(d.currency, d.style)).append('\n')
            for (g in StarterGroup.entries) {
                val accounts = on.filter { it.group == g }
                if (accounts.isEmpty()) continue
                append("\n; ").append(g.label).append(":\n")
                for (a in accounts) append("account ").append(a.name.padEnd(width)).append("  ; type: ").append(letter(a.type)).append('\n')
            }
        }
    }

    private fun letter(t: AccountType) = when (t) {
        AccountType.ASSET -> "A"
        AccountType.CASH -> "C"
        AccountType.LIABILITY -> "L"
        AccountType.EQUITY -> "E"
        AccountType.REVENUE -> "R"
        AccountType.EXPENSE -> "X"
    }

    /** What's wrong with [d], or null: its text is read back as a journal and must say what was chosen. */
    fun problem(d: NewJournalDraft, today: LocalDate): String? {
        if (d.currency.isBlank()) return "Choose a currency"
        if (d.accounts.none { it.on }) return "Choose at least one account"
        withBalances(d).firstOrNull { balanceProblem(d, it) != null }?.let { return "${it.name}: what's in it isn't an amount" }
        return try {
            val j = JournalParser(today).parse(text(d, today))
            val on = d.accounts.filter { it.on }
            when {
                d.currency !in j.styles.commodities() -> "That currency wouldn't be read back as ${d.currency}"
                on.any { it.name !in j.declaredAccounts || j.accountType(it.name) != it.type } -> "One of the accounts wouldn't be read back as chosen"
                balances(d).any { (a, q) -> j.transactions.flatMap { it.postings }.none { it.account == a.name && it.amount.quantity.compareTo(q) == 0 } } ->
                    "One of the opening balances wouldn't be read back as entered"
                else -> null
            }
        } catch (e: JournalException) {
            e.message
        } catch (e: EntryException) {
            e.message
        }
    }
}
