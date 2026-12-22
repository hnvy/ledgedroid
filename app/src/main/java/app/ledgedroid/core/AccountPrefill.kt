package app.ledgedroid.core

/** Where adding from an account puts it (Settings › Adding transactions › Add from account pages). */
enum class PrefillSlot(val label: String) {
    AUTOMATIC("Automatic (by account type)"),
    ACCOUNT1("Account 1"),
    ACCOUNT2("Account 2"),
}

/**
 * Adding a transaction from an account's page (its + button, or its long-press menu): the account is put in
 * Account 1 or Account 2 of the new transaction. Automatically, by its type: the money accounts (assets, cash,
 * liabilities), where money comes from, in Account 2; the others (expenses, income…), what it's for, in Account 1.
 */
object AccountPrefill {
    /** 0 for Account 1, 1 for Account 2. */
    fun slot(journal: Journal?, account: String, choice: PrefillSlot): Int = when (choice) {
        PrefillSlot.ACCOUNT1 -> 0
        PrefillSlot.ACCOUNT2 -> 1
        PrefillSlot.AUTOMATIC -> when (journal?.accountType(account)) {
            AccountType.ASSET, AccountType.CASH, AccountType.LIABILITY -> 1
            else -> 0
        }
    }

    /** [draft] with [account] in posting [slot] (there being at least two postings). */
    fun into(draft: TransactionDraft, account: String, slot: Int): TransactionDraft {
        val postings = draft.postings.toMutableList()
        while (postings.size < maxOf(2, slot + 1)) postings.add(DraftPosting(commodity = postings.firstOrNull()?.commodity.orEmpty()))
        postings[slot] = postings[slot].copy(account = account)
        return draft.copy(postings = postings)
    }

    /**
     * Whether Intelligent mode may still fill the postings in from a similar transaction: nothing typed yet but
     * (at most) the account put in from its page.
     */
    fun canFillAround(postings: List<DraftPosting>): Boolean =
        postings.all { it.amount.isBlank() && it.cost.isBlank() && it.assertion.isBlank() } && postings.count { it.account.isNotBlank() } <= 1

    /**
     * [filled] (from a similar transaction) keeping the account that was put in [postings] from its page, in its
     * place, if the similar transaction didn't have it: Corner Cafe's expenses:food $4 / assets:cash, from
     * assets:checking's page, is expenses:food $4 / assets:checking.
     */
    fun keep(postings: List<DraftPosting>, filled: List<DraftPosting>): List<DraftPosting> {
        val i = postings.indexOfFirst { it.account.isNotBlank() }
        if (i < 0) return filled
        val account = postings[i].account
        if (filled.any { it.account == account }) return filled
        val out = filled.toMutableList()
        while (out.size <= i) out.add(DraftPosting(commodity = out.firstOrNull()?.commodity.orEmpty()))
        out[i] = out[i].copy(account = account)
        return out
    }
}
