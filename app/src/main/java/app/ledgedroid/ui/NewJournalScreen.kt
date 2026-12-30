package app.ledgedroid.ui

import java.math.BigDecimal
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePicker
import androidx.compose.foundation.text.KeyboardOptions
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import app.ledgedroid.core.AmountStyle
import app.ledgedroid.core.NewJournal
import app.ledgedroid.core.NewJournalDraft
import app.ledgedroid.core.StarterAccount
import app.ledgedroid.core.StarterGroup
import java.time.LocalDate

private val STEPS = listOf("Currency", "Accounts", "Opening balances", "Save it")

/** Making a new journal in steps: its currency, the accounts to start with, what's in them now, then a look at it and where to save it. */
@Composable
fun NewJournalScreen(draft: NewJournalDraft, onChange: (NewJournalDraft) -> Unit, onCreate: () -> Unit, onClose: () -> Unit) {
    var step: Int by rememberSaveable { mutableIntStateOf(0) }
    val back: () -> Unit = { if (step > 0) step -= 1 else onClose() }
    BackHandler(onBack = back)
    val problem: String? = remember(draft) { NewJournal.problem(draft, LocalDate.now()) }
    Scaffold(topBar = { LedgerTopBar("New journal", back, subtitle = "Step ${step + 1} of ${STEPS.size}: ${STEPS[step]}") }) { padding ->
        Column(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (step) {
                    0 -> CurrencyStep(draft, onChange)
                    1 -> AccountsStep(draft, onChange)
                    2 -> BalancesStep(draft, onChange)
                    else -> PreviewStep(draft)
                }
            }
            // What's wrong with what's been chosen, once it's this step's or an earlier one's.
            val balancesWrong: Boolean = NewJournal.withBalances(draft).any { NewJournal.balanceProblem(draft, it) != null }
            val shown: String? = problem?.takeIf {
                when (step) {
                    0 -> draft.currency.isBlank()
                    1 -> !balancesWrong
                    else -> true
                }
            }
            if (shown != null) Text(
                shown, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = back) { Text(if (step == 0) "Cancel" else "Back") }
                Spacer(Modifier.weight(1f))
                if (step < STEPS.lastIndex) Button(onClick = { step += 1 }, enabled = shown == null) {
                    Text(if (step == 2 && NewJournal.withBalances(draft).all { it.balance.isBlank() }) "Skip" else "Next")
                }
                else Button(onClick = onCreate, enabled = problem == null) { Text("Choose where to save it") }
            }
        }
    }
}

@Composable
private fun CurrencyStep(draft: NewJournalDraft, onChange: (NewJournalDraft) -> Unit) {
    val own: String = remember { draft.currency } // the phone's, offered first
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Which currency do you mostly use? A symbol or a code; you can use others in the journal too.", style = MaterialTheme.typography.bodyLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (listOf(own) + NewJournal.CURRENCIES).filter { it.isNotEmpty() }.distinct().forEach { c ->
                FilterChip(selected = draft.currency == c, onClick = { onChange(NewJournal.withCurrency(draft, c)) }, label = { Text(c) })
            }
        }
        OutlinedTextField(
            value = draft.currency,
            onValueChange = { onChange(NewJournal.withCurrency(draft, it)) },
            label = { Text("Currency") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (draft.currency.isNotBlank()) {
            Text("How should amounts look?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            // The order stays put while one is being picked.
            val first: AmountStyle = remember(draft.currency) { draft.style }
            NewJournal.styles(draft.currency, first).forEach { st ->
                Row(Modifier.fillMaxWidth().clickable { onChange(draft.copy(style = st)) }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = st == draft.style, onClick = { onChange(draft.copy(style = st)) })
                    Text(NewJournal.preview(draft.currency, st), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

/** An account being named: one there ([old]), or a new one in [group]. */
private class Naming(val group: StarterGroup, val old: StarterAccount?)

@Composable
private fun AccountsStep(draft: NewJournalDraft, onChange: (NewJournalDraft) -> Unit) {
    var naming: Naming? by remember { mutableStateOf<Naming?>(null) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item(key = "intro") {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Accounts are where money sits and what it's for. These suit most people: untick what you don't need.", style = MaterialTheme.typography.bodyLarge)
                Text("You can add, rename and leave out accounts later too.", style = MaterialTheme.typography.bodySmall, color = LocalLedgerColors.current.mutedInk)
                Text("Add accounts for:", style = MaterialTheme.typography.titleSmall)
            }
        }
        item(key = "extras") {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NewJournal.EXTRAS.keys.forEach { extra ->
                    val on = draft.accounts.any { it.extra == extra }
                    FilterChip(selected = on, onClick = { onChange(NewJournal.withExtra(draft, extra, !on)) }, label = { Text(extra) })
                }
            }
        }
        StarterGroup.entries.forEach { group ->
            item(key = "g:" + group.name) {
                Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(group.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { naming = Naming(group, null) }) { Text("Add your own") }
                }
            }
            items(draft.accounts.filter { it.group == group }, key = { "a:" + it.name }) { a ->
                val toggle: () -> Unit = { onChange(draft.copy(accounts = draft.accounts.map { if (it.name == a.name) it.copy(on = !it.on) else it })) }
                Row(Modifier.fillMaxWidth().clickable(onClick = toggle).padding(start = 12.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = a.on, onCheckedChange = { toggle() })
                    Text(a.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = { naming = Naming(group, a) }) { Icon(Icons.Default.Edit, contentDescription = "Rename ${a.name}") }
                }
            }
        }
    }
    naming?.let { n ->
        StarterNameDialog(
            n,
            others = draft.accounts.map { it.name } - setOfNotNull(n.old?.name),
            onSave = { name ->
                onChange(
                    draft.copy(
                        accounts = if (n.old != null) draft.accounts.map { if (it.name == n.old.name) it.copy(name = name, on = true) else it }
                        else draft.accounts + StarterAccount(name, n.group)
                    )
                )
                naming = null
            },
            onDismiss = { naming = null },
        )
    }
}

@Composable
private fun StarterNameDialog(naming: Naming, others: List<String>, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text: String by remember { mutableStateOf(naming.old?.name.orEmpty()) }
    val problem: String? = if (text.isBlank()) null else NewJournal.accountProblem(text, naming.group, others)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (naming.old == null) "Add an account" else "Rename the account") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Name") },
                supportingText = {
                    Text(problem ?: if (text.isBlank()) "Use : for an account inside another, eg food:snacks" else "It'll be ${NewJournal.fullName(text, naming.group)}")
                },
                isError = problem != null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(NewJournal.fullName(text, naming.group)) }, enabled = text.isNotBlank() && problem == null) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** What's in each account now (or owed on it), to start from: all optional. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BalancesStep(draft: NewJournalDraft, onChange: (NewJournalDraft) -> Unit) {
    val lc = LocalLedgerColors.current
    var pickingDate: Boolean by remember { mutableStateOf(false) }
    val date: LocalDate = draft.openingDate ?: LocalDate.now()
    val accounts: List<StarterAccount> = NewJournal.withBalances(draft)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item(key = "intro") {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (accounts.isEmpty()) "None of the accounts you chose hold or owe money, so there's nothing to fill in here."
                    else "How much is in each account? This makes the app's balances match your bank's. Leave any empty, or skip this and add them later.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (accounts.isNotEmpty()) TextButton(onClick = { pickingDate = true }, contentPadding = PaddingValues(0.dp)) {
                    Text(if (date == LocalDate.now()) "As of today" else "As of $date")
                }
            }
        }
        listOf(StarterGroup.HAVE, StarterGroup.OWE).forEach { group ->
            val own = accounts.filter { it.group == group }
            if (own.isNotEmpty()) item(key = "g:" + group.name) {
                Text(group.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp))
            }
            items(own, key = { "b:" + it.name }) { a ->
                val wrong: String? = NewJournal.balanceProblem(draft, a)
                val amount: BigDecimal? = NewJournal.amount(a.balance, draft.currency, draft.style)
                OutlinedTextField(
                    value = a.balance,
                    onValueChange = { v -> onChange(draft.copy(accounts = draft.accounts.map { if (it.name == a.name) it.copy(balance = v) else it })) },
                    label = { Text(a.name) },
                    placeholder = { Text(if (group == StarterGroup.OWE) "How much you owe" else "How much is in it") },
                    supportingText = {
                        Text(wrong ?: if (amount == null) "" else if (group == StarterGroup.OWE) "You owe ${NewJournal.show(draft, amount)}" else NewJournal.show(draft, amount))
                    },
                    isError = wrong != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 2.dp),
                )
            }
        }
        val balances = NewJournal.balances(draft)
        if (balances.isNotEmpty()) item(key = "total") {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                Text(
                    "In all: ${NewJournal.show(draft, balances.fold(BigDecimal.ZERO) { sum, (_, q) -> sum + q })}",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text("What you have, less what you owe", style = MaterialTheme.typography.bodySmall, color = lc.mutedInk)
            }
        }
    }
    if (pickingDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.utcMillis())
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    val day: Long? = state.selectedDateMillis
                    if (day != null) onChange(draft.copy(openingDate = day.utcDate()))
                    pickingDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingDate = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun PreviewStep(draft: NewJournalDraft) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "This is your journal: a text file that hledger on a computer reads too. Next, choose the folder to keep it in; " +
                    "a synced one lets you use it on other devices.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.small) {
            Text(
                remember(draft) { NewJournal.text(draft, LocalDate.now()) },
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                softWrap = false,
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(12.dp),
            )
        }
    }
}
