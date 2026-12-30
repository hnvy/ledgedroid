package app.ledgedroid.core

/** Autocompletion for the add-transaction form, from what the journal already contains. */
class EntrySuggestions private constructor(
    private val accountUses: Map<String, Int>,
    private val commodityUses: Map<String, Int>,
    /** Payees (the part of the description before |), most recently used first. */
    val payees: List<String>,
    /** Payees declared with payee directives, in declaration order. */
    val declaredPayees: List<String> = emptyList(),
    /**
     * Accounts never suggested when adding (Settings › Adding transactions › Accounts not suggested), each
     * with its subaccounts: closed or opening-balance accounts, say. Typed in full, they're still taken.
     */
    val notSuggested: Set<String> = emptySet(),
    /**
     * Account nicknames (Settings › Adding transactions › Account nicknames): account → nickname, eg
     * assets:bank:saving:restricted → "short saver". Typed when adding, a nickname becomes its account; only
     * full account names are written to the journal.
     */
    val nicknames: Map<String, String> = emptyMap(),
) {
    constructor(journal: Journal) : this(
        accountUses = HashMap<String, Int>().also { uses ->
            for (t in journal.transactions) for (p in t.postings) if (!p.generated) uses.merge(p.account, 1, Int::plus)
            for (a in journal.declaredAccounts) uses.putIfAbsent(a, 0)
        },
        commodityUses = HashMap<String, Int>().also { uses ->
            for (t in journal.transactions) for (p in t.postings) {
                if (!p.generated && !p.inferred) uses.merge(p.amount.commodity, 1, Int::plus)
            }
            // Declared but not used yet: a new journal's currency is known before its first transaction.
            for (c in journal.styles.commodities()) if (c.isNotEmpty()) uses.putIfAbsent(c, 0)
        },
        payees = LinkedHashSet<String>().also { recent ->
            for (t in journal.transactions.asReversed()) {
                val payee = Payees.of(t.description)
                if (payee.isNotEmpty()) recent.add(payee)
            }
        }.toList(),
        declaredPayees = journal.declaredPayees,
    )

    private val declaredPayeeSet: Set<String> = declaredPayees.toHashSet()

    /** Whether the journal declares any payees. */
    val hasDeclaredPayees: Boolean get() = declaredPayees.isNotEmpty()

    fun isDeclaredPayee(payee: String): Boolean = payee.trim() in declaredPayeeSet

    /** Every payee: those used, the most recent first, then those declared but never used, in declaration order. */
    private val allPayees: List<String> by lazy {
        val used = payees.toHashSet()
        payees + declaredPayees.filter { it !in used }
    }

    /** Declared payees, the most recently used first, then those never used in declaration order. */
    private val declaredByRecency: List<String> by lazy {
        val used = payees.filter { it in declaredPayeeSet }
        val usedSet = used.toHashSet()
        used + declaredPayees.filter { it !in usedSet }
    }

    /** Accounts, most used first. Declared but unused accounts come last. */
    val accounts: List<String> =
        accountUses.keys.sortedWith(compareByDescending<String> { accountUses.getValue(it) }.thenBy { it })

    /** Commodity symbols, most used first. */
    val commodities: List<String> =
        commodityUses.keys.sortedWith(compareByDescending<String> { commodityUses.getValue(it) }.thenBy { it })

    /** The commodity to suggest for a new amount. */
    val defaultCommodity: String = commodities.firstOrNull() ?: ""

    /**
     * These suggestions plus a transaction just added, without reading the journal again, so the next
     * transaction in a row can use its payee and accounts straight away.
     */
    fun including(draft: TransactionDraft): EntrySuggestions {
        val accounts = HashMap(accountUses)
        val commodities = HashMap(commodityUses)
        for (i in draft.used) {
            val p = draft.postings[i]
            accounts.merge(p.account.trim(), 1, Int::plus)
            if (p.amount.isNotBlank()) commodities.merge(p.commodity.trim(), 1, Int::plus)
        }
        val payee = draft.payee.trim()
        val payees = if (payee.isEmpty()) payees else listOf(payee) + payees.filter { it != payee }
        return EntrySuggestions(accounts, commodities, payees, declaredPayees, notSuggested, nicknames)
    }

    /** These suggestions with [nicknames] (account → nickname). */
    fun withNicknames(nicknames: Map<String, String>): EntrySuggestions =
        if (nicknames == this.nicknames) this else EntrySuggestions(accountUses, commodityUses, payees, declaredPayees, notSuggested, nicknames)

    /** Nickname → account, by the nickname as it's compared (see [nicknameKey]). */
    private val byNickname: Map<String, String> by lazy { nicknames.entries.associate { (a, n) -> nicknameKey(n) to a } }

    /**
     * The account [text] is the nickname of, or null: when it's not a nickname, or when it's an account's real
     * name (a real account wins).
     */
    fun resolveNickname(text: String): String? {
        val t = text.trim()
        if (t.isEmpty() || isKnownAccount(t)) return null
        return byNickname[nicknameKey(t)]
    }

    /** The nickname of [account], if it has one. */
    fun nicknameOf(account: String): String? = nicknames[account]

    /** These suggestions with [accounts] (and their subaccounts) not suggested. */
    fun withNotSuggested(accounts: Set<String>): EntrySuggestions =
        if (accounts == notSuggested) this else EntrySuggestions(accountUses, commodityUses, payees, declaredPayees, accounts, nicknames)

    /** Whether [account] may be suggested: it isn't, nor is it under, an account not suggested. */
    fun isSuggested(account: String): Boolean = notSuggested.none { h -> account == h || account.startsWith("$h:") }

    /** The accounts that are suggested, most used first. */
    private val suggestible: List<String> by lazy { if (notSuggested.isEmpty()) accounts else accounts.filter(::isSuggested) }

    fun isKnownAccount(account: String): Boolean = account.trim() in accountUses

    /**
     * Accounts containing every word typed (words split at spaces or colons, case-insensitive), so
     * "ex din" finds expenses:food:dining. Accounts with a part starting with the last word come first,
     * then the most used. With nothing typed, the most used accounts.
     */
    fun accountsMatching(text: String, limit: Int = 8, intelligent: Boolean = false, fuzzy: Boolean = true): List<String> {
        // Accounts whose nickname starts with what's typed come first ("short" finds short saver's account).
        val key = nicknameKey(text)
        val byNick: List<String> = if (key.isEmpty() || nicknames.isEmpty()) emptyList()
        else nicknames.entries.filter { (a, n) -> nicknameKey(n).startsWith(key) && isSuggested(a) && a != text.trim() }.map { it.key }.sorted()
        if (byNick.isEmpty()) return accountsMatchingNames(text, limit, intelligent, fuzzy)
        return (byNick + accountsMatchingNames(text, limit, intelligent, fuzzy)).distinct().take(limit)
    }

    private fun accountsMatchingNames(text: String, limit: Int, intelligent: Boolean, fuzzy: Boolean): List<String> {
        // Intelligent mode: iadd's matching (words anywhere, or with [fuzzy] the starts of the account's
        // parts), most used first. Stops at [limit] matches rather than checking every account.
        if (intelligent) return suggestible.asSequence().filter { a -> a != text.trim() && Intelligent.matches(text, a, fuzzy) }.take(limit).toList()
        val words = text.lowercase().split(Regex("[\\s:]+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return suggestible.take(limit)
        val last = words.last()
        return suggestible
            .filter { a -> a != text.trim() && a.lowercase().let { l -> words.all { l.contains(it) } } }
            .sortedBy { a -> if (a.lowercase().split(':').any { it.startsWith(last) }) 0 else 1 }
            .take(limit)
    }

    /**
     * Payees containing the text, those starting with it first, then the most recent. With
     * [declaredOnly], only payees declared with a payee directive (including declared ones not used yet).
     */
    fun payeesMatching(text: String, limit: Int = 6, declaredOnly: Boolean = false, intelligent: Boolean = false): List<String> {
        val t = text.trim().lowercase()
        // Declared payees count even before they're used in a transaction.
        val from = if (declaredOnly) declaredByRecency else allPayees
        if (t.isEmpty()) return from.take(limit)
        return from
            // Intelligent mode: every word typed, anywhere in the payee ("cafe corner" finds Corner Cafe).
            .filter { (if (intelligent) Intelligent.matches(t, it) else it.lowercase().contains(t)) && it != text.trim() }
            .sortedBy { if (it.lowercase().startsWith(t)) 0 else 1 }
            .take(limit)
    }

    /** Whether [text] is exactly a payee the journal has (or declares). */
    fun isKnownPayee(text: String): Boolean = text.trim().let { it in declaredPayeeSet || it in payeeSet }

    private val payeeSet: Set<String> by lazy { payees.toHashSet() }

    fun isKnownCommodity(text: String): Boolean = text.trim() in commodityUses

    fun commoditiesMatching(text: String, limit: Int = 6): List<String> {
        val t = text.trim().lowercase()
        return commodities.filter { it.isNotEmpty() && it.lowercase().contains(t) && it != text.trim() }.take(limit)
    }
}

/** A nickname as compared: case and extra spaces don't matter ("Short  Saver" is short saver). */
fun nicknameKey(nickname: String): String = nickname.trim().lowercase().replace(Regex("\\s+"), " ")

/**
 * What's wrong with giving [account] the nickname [nickname], or null. [nicknames] are the others (account →
 * nickname), [accounts] the journal's accounts: a nickname can't be another account's real name, or another's
 * nickname, and can't have a ":" or a tab (it would look like an account name, or end it).
 */
fun nicknameProblem(nickname: String, account: String, nicknames: Map<String, String>, accounts: Collection<String>): String? {
    val n = nickname.trim()
    if (n.isEmpty()) return "Type a nickname, eg short saver"
    if (':' in n) return "A nickname can't have a : (that's for account names)"
    if ('\t' in n) return "A nickname can't have a tab"
    val key = nicknameKey(n)
    if (accounts.any { it.lowercase() == key && it != account }) return "That's an account's real name"
    nicknames.entries.firstOrNull { (a, other) -> a != account && nicknameKey(other) == key }?.let { return "Already the nickname of ${it.key}" }
    return null
}
