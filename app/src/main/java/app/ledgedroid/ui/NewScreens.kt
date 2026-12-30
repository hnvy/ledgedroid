package app.ledgedroid.ui

import app.ledgedroid.core.ShareParse
import app.ledgedroid.core.LookupTarget
import app.ledgedroid.core.LookupTable
import app.ledgedroid.core.LookupEntry
import app.ledgedroid.core.QuickAdd
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.ledgedroid.AlertSettings
import app.ledgedroid.core.AccountType
import app.ledgedroid.core.Entry
import app.ledgedroid.core.EntrySuggestions
import app.ledgedroid.core.Health
import app.ledgedroid.core.HealthKind
import app.ledgedroid.core.Journal
import app.ledgedroid.core.Payees
import app.ledgedroid.core.Schedule
import app.ledgedroid.core.SharePattern
import app.ledgedroid.core.SharedEntry
import app.ledgedroid.core.Template
import java.time.LocalDate

// ====================================================================== the change preview

/**
 * A change across the journal, before it's made: every line it changes (before, crossed out, and after),
 * what matches but can't be changed here and why, and Apply (with Undo afterwards) or Cancel.
 */
@Composable
fun EditPreviewDialog(pending: LedgerViewModel.PendingEdit, onApply: () -> Unit, onCancel: () -> Unit) {
    val lc = LocalLedgerColors.current
    val plan = pending.plan
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(plan.what) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    when (val n = plan.changes.size) {
                        0 -> "Nothing in the journal file needs changing."
                        1 -> "1 line of the journal changes:"
                        else -> "$n lines of the journal change:"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                plan.changes.take(300).forEach { c ->
                    Column {
                        Text(if (c.before == null) "New line after line ${c.line}" else "Line ${c.line}", style = MaterialTheme.typography.labelSmall, color = lc.mutedInk)
                        if (c.before != null) {
                            Text(c.before.trim(), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error, textDecoration = TextDecoration.LineThrough)
                        }
                        Text(c.after.trim().ifEmpty { "(blank line)" }, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (plan.changes.size > 300) Text("…and ${plan.changes.size - 300} more", color = lc.mutedInk)
                plan.notChanged.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = lc.mutedInk) }
                if (!plan.isEmpty) Text("Undo is offered afterwards.", style = MaterialTheme.typography.bodySmall, color = lc.mutedInk)
            }
        },
        confirmButton = { TextButton(onClick = onApply, enabled = !plan.isEmpty) { Text("Change ${plan.changes.size}") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancel") } },
    )
}

/** Type an account name, with the journal's accounts suggested; [detail] says what happens. */
@Composable
fun AccountNameDialog(
    title: String,
    initial: String,
    detail: String,
    confirm: String,
    suggestions: EntrySuggestions?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    var focused by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(detail, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = text, onValueChange = { text = it }, singleLine = true, label = { Text("Account") },
                    isError = text.contains("  ") || text.contains('\t'),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                )
                if (focused) SuggestionList(suggestions?.accountsMatching(text, 5).orEmpty(), onPick = { text = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim()) }, enabled = text.isNotBlank() && text.trim() != initial && !text.contains("  ")) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Choose which of [payee]'s accounts to move, and where to: shown before anything changes. */
@Composable
fun RecategoriseDialog(journal: Journal, payee: String, suggestions: EntrySuggestions?, onConfirm: (String, String) -> Unit, onDismiss: () -> Unit) {
    val accounts = remember(journal, payee) {
        journal.transactions.filter { !it.forecast && Payees.of(it.description) == payee }.flatMap { it.postings }
            .groupingBy { it.account }.eachCount().entries.sortedWith(
                // The category side first (eg expenses), the money side (bank, card) last.
                compareBy<Map.Entry<String, Int>> { journal.accountType(it.key) in setOf(AccountType.ASSET, AccountType.CASH, AccountType.LIABILITY) }
                    .thenByDescending { it.value }
            ).map { it.key }
    }
    var from by remember { mutableStateOf(accounts.firstOrNull()) }
    var to by remember { mutableStateOf("") }
    var focused by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Recategorise $payee") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Move the postings to", style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { a -> FilterChip(selected = a == from, onClick = { from = a }, label = { Text(a, maxLines = 1) }) }
                }
                Text("in every $payee transaction to", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = to, onValueChange = { to = it }, singleLine = true, label = { Text("Account") },
                    modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                )
                if (focused) SuggestionList(suggestions?.accountsMatching(to, 5).orEmpty(), onPick = { to = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { from?.let { onConfirm(it, to.trim()) } }, enabled = from != null && to.isNotBlank() && to.trim() != from) { Text("Show changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ====================================================================== journal health

/**
 * Journal health, like hledger check: accounts used but not declared, payees not declared (once any are),
 * dates out of order, failed balance assertions. Declarations are fixed with a tap (shown first, with
 * Undo); the others open the transaction to fix.
 */
@Composable
fun HealthScreen(journal: Journal, onDeclare: (List<String>, List<String>) -> Unit, onOpenTransaction: (Int) -> Unit, onBack: () -> Unit) {
    val lc = LocalLedgerColors.current
    val issues = remember(journal) { Health.check(journal) }
    Scaffold(topBar = { LedgerTopBar("Journal health", onBack, subtitle = if (issues.isEmpty()) "All checks pass" else "${issues.size} to look at") }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (issues.isEmpty()) item {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Check, null, tint = lc.rule); Spacer(Modifier.width(8.dp)); Text("All checks pass", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("Every account used is declared, " + (if (journal.declaredPayees.isEmpty()) "" else "every payee is declared, ") +
                            "dates are in order in each file, and balance assertions hold.", color = lc.mutedInk)
                    if (journal.declaredPayees.isEmpty()) Text("Payees are checked once the journal declares some (payee directives).",
                        style = MaterialTheme.typography.bodySmall, color = lc.mutedInk)
                }
            }
            for ((kind, group) in issues.groupBy { it.kind }) {
                item(key = "h:$kind") {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${kind.title} (${group.size})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        if (group.size > 1) when (kind) {
                            HealthKind.UNDECLARED_ACCOUNT -> TextButton(onClick = { onDeclare(group.mapNotNull { it.name }, emptyList()) }) { Text("Declare all") }
                            HealthKind.UNDECLARED_PAYEE -> TextButton(onClick = { onDeclare(emptyList(), group.mapNotNull { it.name }) }) { Text("Declare all") }
                            else -> Unit
                        }
                    }
                }
                items(group, key = { "${it.kind}:${it.message}" }) { issue ->
                    val opens = issue.transactionIndex
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = opens != null) { opens?.let(onOpenTransaction) }.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Warning, null, tint = lc.mutedInk, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(issue.message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        when (issue.kind) {
                            HealthKind.UNDECLARED_ACCOUNT -> TextButton(onClick = { onDeclare(listOfNotNull(issue.name), emptyList()) }) { Text("Declare") }
                            HealthKind.UNDECLARED_PAYEE -> TextButton(onClick = { onDeclare(emptyList(), listOfNotNull(issue.name)) }) { Text("Declare") }
                            else -> if (opens != null) Text("Open", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

// ====================================================================== share patterns

/** What a shared message was read as, for the "Try it" boxes: each part found, the amount with its direction. */
private fun describeShared(e: SharedEntry, templates: List<Template>): String = listOfNotNull(
    e.signedAmount?.let { "amount $it" + if (e.moneyIn) " (money in)" else "" },
    e.payee?.let { "payee $it" }, e.note?.let { "note $it" }, e.date?.let { "date $it" },
    e.account?.let { "account $it" }, e.account2?.let { "second account $it" },
    e.status?.let { "status " + QuickAdd.markOf(it).trim() }, e.code?.let { "code ($it)" },
    e.commentText?.let { "comment $it" },
    e.lookedUp.takeIf { it.isNotEmpty() }?.let { "looked up " + it.joinToString("; ") },
    e.templateId?.let { id -> "template ${templates.firstOrNull { it.id == id }?.name ?: id}" },
).joinToString(", ").ifEmpty { "nothing found" }

/**
 * The person's patterns for reading shared text, tried in order before the built-in reading, with a box
 * to try text against them and see what each would pick out.
 */
@Composable
fun SharePatternsScreen(
    patterns: List<SharePattern>,
    templates: List<Template>,
    onChange: (List<SharePattern>) -> Unit,
    read: (String, List<SharePattern>) -> SharedEntry,
    onBack: () -> Unit,
    /** Lookup tables: a captured value to an account; and whether they're used at all. */
    tables: List<LookupTable> = emptyList(),
    onTables: (List<LookupTable>) -> Unit = {},
    lookupsOn: Boolean = true,
    onLookupsOn: (Boolean) -> Unit = {},
) {
    val lc = LocalLedgerColors.current
    var sample by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<SharePattern?>(null) }
    var editingTable: LookupTable? by remember { mutableStateOf<LookupTable?>(null) }
    Scaffold(
        topBar = { LedgerTopBar("Share patterns", onBack) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = SharePattern("p" + System.currentTimeMillis(), "", "") }) { Icon(Icons.Default.Add, "Add a pattern") }
        },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text("Share a bank message, a notification's text or a note to Ledgedroid to start quick add with the amount, " +
                        "date and payee filled in. Your patterns are tried first, in order, then Ledgedroid's own reading of common wording.",
                    style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text("A pattern is a regular expression (ignoring case) whose named groups pick things out: (?<amount>…), (?<currency>…), " +
                        "(?<payee>…), (?<date>…), (?<account>…) and (?<account2>…) (the first account and the second, eg the bank), " +
                        "(?<note>…) (after the payee's |), (?<comment>…), (?<tags>…), (?<code>…) (a reference, written as (A1B2C3)), " +
                        "(?<status>…) (* or cleared, ! or pending), and (?<credit>…), which, when it matches (CR, credited), makes the " +
                        "amount money in. A group named tag and a name, like (?<tagCard>[0-9]{4}), keeps it as the tag card:1234. " +
                        "For example: spent (?<amount>[0-9.,]+) (?<currency>[A-Z]{3}) at (?<payee>.+?) on",
                    style = MaterialTheme.typography.bodySmall, color = lc.mutedInk, fontFamily = FontFamily.Default)
            }
            item {
                OutlinedTextField(value = sample, onValueChange = { sample = it }, label = { Text("Try it: paste a message") },
                    minLines = 2, modifier = Modifier.fillMaxWidth())
                if (sample.isNotBlank()) {
                    val e = read(sample, patterns)
                    Text(
                        (if (e.matchedBy != null) "Pattern \"${e.matchedBy}\": " else "Built-in reading: ") + describeShared(e, templates),
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            if (patterns.isEmpty()) item { Text("No patterns yet: the built-in reading is used.", color = lc.mutedInk) }
            items(patterns, key = { it.id }) { p ->
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.medium) {
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name.ifEmpty { "(no name)" }, style = MaterialTheme.typography.bodyLarge)
                            Text(p.regex, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, color = lc.mutedInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            p.problem?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                        }
                        Switch(checked = p.enabled, onCheckedChange = { on -> onChange(patterns.map { if (it.id == p.id) it.copy(enabled = on) else it }) })
                        val i = patterns.indexOf(p)
                        if (i > 0) IconButton(onClick = { onChange(patterns.toMutableList().apply { add(i - 1, removeAt(i)) }) }) { Icon(Icons.Default.KeyboardArrowUp, "Try it earlier") }
                        IconButton(onClick = { editing = p }) { Icon(Icons.Default.Edit, "Edit") }
                        IconButton(onClick = { onChange(patterns - p) }) { Icon(Icons.Default.Delete, "Delete") }
                    }
                }
            }
            // Lookup tables: a captured value (a card's digits) to the account it means.
            item(key = "lookups") {
                Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth().clickable { onLookupsOn(!lookupsOn) }, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Lookup tables", style = MaterialTheme.typography.titleMedium)
                            Text("Map a captured value to an account, eg card 4821 → liabilities:visa, so one pattern serves every card at a bank.",
                                style = MaterialTheme.typography.bodySmall, color = lc.mutedInk)
                        }
                        Switch(checked = lookupsOn, onCheckedChange = onLookupsOn)
                    }
                }
            }
            items(tables, key = { "t:" + it.id }) { t ->
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.medium) {
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.name.ifEmpty { "(no name)" }, style = MaterialTheme.typography.bodyLarge)
                            Text("${t.group} → ${t.target.label} · ${t.entries.size} row${if (t.entries.size == 1) "" else "s"}" +
                                    if (!lookupsOn) " (lookup tables are off)" else "",
                                style = MaterialTheme.typography.bodySmall, color = lc.mutedInk)
                        }
                        Switch(checked = t.enabled, onCheckedChange = { on -> onTables(tables.map { if (it.id == t.id) it.copy(enabled = on) else it }) })
                        IconButton(onClick = { editingTable = t }) { Icon(Icons.Default.Edit, "Edit") }
                        IconButton(onClick = { onTables(tables - t) }) { Icon(Icons.Default.Delete, "Delete") }
                    }
                }
            }
            item(key = "addTable") {
                TextButton(onClick = { editingTable = LookupTable("l" + System.currentTimeMillis(), "", "card") }) { Text("Add a lookup table") }
            }
        }
    }
    editing?.let { p ->
        SharePatternDialog(p, templates, sample, read, onSave = { saved ->
            onChange(if (patterns.any { it.id == saved.id }) patterns.map { if (it.id == saved.id) saved else it } else patterns + saved)
            editing = null
        }, onDismiss = { editing = null })
    }
    editingTable?.let { t ->
        // The groups the patterns name (and card, which the built-in reading offers), to choose from.
        val groups = (patterns.flatMap { ShareParse.groupNames(it.regex) } + "card").distinct()
        LookupTableDialog(t, groups, onSave = { saved ->
            onTables(if (tables.any { it.id == saved.id }) tables.map { if (it.id == saved.id) saved else it } else tables + saved)
            editingTable = null
        }, onDismiss = { editingTable = null })
    }
}

/** A lookup table's name, the group it reads, the account it fills, and its rows (value → account). */
@Composable
private fun LookupTableDialog(table: LookupTable, groups: List<String>, onSave: (LookupTable) -> Unit, onDismiss: () -> Unit) {
    var name: String by remember { mutableStateOf(table.name) }
    var group: String by remember { mutableStateOf(table.group) }
    var target: LookupTarget by remember { mutableStateOf(table.target) }
    var rows: List<LookupEntry> by remember { mutableStateOf(table.entries.ifEmpty { listOf(LookupEntry("", "")) }) }
    val saved = table.copy(name = name.trim(), group = group.trim(), target = target,
        entries = rows.filter { it.value.isNotBlank() && it.account.isNotBlank() }.map { LookupEntry(it.value.trim(), it.account.trim()) })
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (table.group.isEmpty()) "New lookup table" else "Edit lookup table") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name, eg My cards") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = group, onValueChange = { group = it.filter(Char::isLetterOrDigit) }, singleLine = true,
                    label = { Text("The group it reads") }, supportingText = { Text("A named group in your patterns, eg card for (?<card>[0-9]{4})") },
                    modifier = Modifier.fillMaxWidth())
                if (groups.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    groups.forEach { g -> FilterChip(selected = group == g, onClick = { group = g }, label = { Text(g) }) }
                }
                Text("Fills", style = MaterialTheme.typography.bodySmall)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    LookupTarget.entries.forEachIndexed { i, t ->
                        SegmentedButton(selected = target == t, onClick = { target = t }, shape = SegmentedButtonDefaults.itemShape(i, LookupTarget.entries.size), icon = {}) {
                            Text(t.label)
                        }
                    }
                }
                Text("Each value, and the account it means:", style = MaterialTheme.typography.bodySmall)
                rows.forEachIndexed { i, r ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = r.value, onValueChange = { v -> rows = rows.toMutableList().also { it[i] = r.copy(value = v) } },
                            label = { Text("Value") }, singleLine = true, modifier = Modifier.weight(0.4f))
                        OutlinedTextField(value = r.account, onValueChange = { v -> rows = rows.toMutableList().also { it[i] = r.copy(account = v) } },
                            label = { Text("Account") }, singleLine = true, modifier = Modifier.weight(0.6f))
                        IconButton(onClick = { rows = rows.filterIndexed { j, _ -> j != i } }) { Icon(Icons.Default.Delete, "Remove row") }
                    }
                }
                TextButton(onClick = { rows = rows + LookupEntry("", "") }) { Text("Add a row") }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(saved) }, enabled = saved.group.isNotEmpty() && saved.entries.isNotEmpty()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SharePatternDialog(
    pattern: SharePattern,
    templates: List<Template>,
    sample: String,
    read: (String, List<SharePattern>) -> SharedEntry,
    onSave: (SharePattern) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(pattern.name) }
    var regex by remember { mutableStateOf(pattern.regex) }
    var templateId by remember { mutableStateOf(pattern.templateId) }
    var moneyIn: Boolean by remember { mutableStateOf(pattern.moneyIn) }
    val draft = pattern.copy(name = name.trim(), regex = regex, templateId = templateId, moneyIn = moneyIn)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (pattern.regex.isEmpty()) "New pattern" else "Edit pattern") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name, eg My bank") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = regex, onValueChange = { regex = it }, label = { Text("Pattern") }, minLines = 2,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    isError = regex.isNotEmpty() && draft.problem != null, supportingText = { (draft.problem.takeIf { regex.isNotEmpty() })?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth())
                // Which way the money goes: in (a refund, a salary) makes the amount negative on the first account.
                Row(Modifier.fillMaxWidth().clickable { moneyIn = !moneyIn }, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Amounts are money in", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (moneyIn) "Refunds, salary and the like: the amount goes in negative. A (?<credit>…) group that matches turns it round."
                            else "Spending: the amount goes in as it is. A (?<credit>…) group that matches (CR, credited) makes it money in.",
                            style = MaterialTheme.typography.bodySmall, color = LocalLedgerColors.current.mutedInk,
                        )
                    }
                    Switch(checked = moneyIn, onCheckedChange = { moneyIn = it })
                }
                if (templates.isNotEmpty()) {
                    Text("When it matches, start from a template:", style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = templateId == null, onClick = { templateId = null }, label = { Text("None") })
                        templates.forEach { t -> FilterChip(selected = templateId == t.id, onClick = { templateId = t.id }, label = { Text(t.name) }) }
                    }
                }
                if (sample.isNotBlank() && draft.problem == null) {
                    val e = read(sample, listOf(draft))
                    Text(if (e.matchedBy == null) "Doesn't match the text being tried." else "Matches the text being tried: " + describeShared(e, templates),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(draft) }, enabled = draft.problem == null) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ====================================================================== reminders

/** When [template]'s transaction recurs, to be reminded on the day; or no reminder. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleDialog(template: Template, onSave: (Schedule?) -> Unit, onDismiss: () -> Unit) {
    val s = template.schedule
    var every by remember { mutableStateOf((s?.every ?: 1).toString()) }
    var unit by remember { mutableStateOf(s?.unit ?: Schedule.Unit.MONTHS) }
    var start by remember { mutableStateOf(s?.start ?: LocalDate.now()) }
    var picking by remember { mutableStateOf(false) }
    val n = every.toIntOrNull()?.takeIf { it in 1..365 }
    val schedule = n?.let { Schedule(it, unit, start) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remind me: ${template.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Every")
                    OutlinedTextField(value = every, onValueChange = { every = it.filter(Char::isDigit).take(3) }, singleLine = true,
                        isError = n == null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.width(72.dp))
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Schedule.Unit.entries.forEachIndexed { i, u ->
                        SegmentedButton(selected = unit == u, onClick = { unit = u }, shape = SegmentedButtonDefaults.itemShape(i, 3), icon = {}) {
                            Text(u.name.lowercase().replaceFirstChar { it.uppercase() })
                        }
                    }
                }
                AssistChip(onClick = { picking = true }, label = { Text("From ${start.format(WEEKDAY_DATE)}") },
                    leadingIcon = { Icon(Icons.Default.DateRange, null, Modifier.size(18.dp)) })
                schedule?.let {
                    Text("${it.describe()}. Next: ${it.nextAfter(LocalDate.now().minusDays(1)).format(WEEKDAY_DATE)}.", style = MaterialTheme.typography.bodySmall)
                }
                Text("A notification comes on the day, unless a ${template.draft.payee.ifEmpty { template.name }} transaction is already in the journal. " +
                        "Tap it to add the transaction from the template.", style = MaterialTheme.typography.bodySmall, color = LocalLedgerColors.current.mutedInk)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(schedule) }, enabled = schedule != null) { Text("Save") } },
        dismissButton = {
            Row {
                if (s != null) TextButton(onClick = { onSave(null) }) { Text("No reminder") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
    if (picking) {
        val state = rememberDatePickerState(initialSelectedDateMillis = start.utcMillis())
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { start = it.utcDate() }; picking = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }
}

// ====================================================================== settings sections

/**
 * Settings › Included files: the folder include directives are read from. Laid out like Backups' folder:
 * a title, what's chosen (in red when the journal includes files that aren't read), and the same button.
 */
@Composable
fun IncludedFilesSection(folder: String?, writable: Boolean, included: List<String>, mentionsIncludes: Boolean, onChoose: () -> Unit, onForget: () -> Unit) {
    val lc = LocalLedgerColors.current
    val name = folder?.let { app.ledgedroid.IncludeFolder.name(android.net.Uri.parse(it)) }
    Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Included files folder", style = MaterialTheme.typography.bodyLarge)
        Text(
            when {
                name == null && mentionsIncludes -> "Not chosen, and this journal includes other files, which aren't read yet. " +
                        "Android only lets Ledgedroid read files it's given, so choose the folder the journal is in (or one above it)."
                name == null -> "Not chosen. If the journal includes other files (include 2026.journal), choose the folder it's in to read them."
                included.isEmpty() -> "$name. Included files are read from here."
                else -> "$name. Reading ${included.size} included file${if (included.size == 1) "" else "s"}: ${included.joinToString()}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (name == null && mentionsIncludes) MaterialTheme.colorScheme.error else lc.mutedInk,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onChoose) { Text(if (name == null) "Choose folder" else if (!writable) "Choose it again" else "Change folder") }
            if (name != null) TextButton(onClick = onForget) { Text("Stop reading them") }
        }
        Text(
            if (name != null && !writable) "Only read so far: choose the folder again to let Ledgedroid change the transactions in these files too."
            else "Transactions in included files can be edited, deleted and marked like any other. New ones go where Settings › Adding " +
                    "transactions says, and renaming or recategorising only changes the main journal.",
            style = MaterialTheme.typography.bodySmall,
            color = if (name != null && !writable) MaterialTheme.colorScheme.error else lc.mutedInk,
        )
    }
}

/** Settings › Notifications: reminders for recurring transactions. */
@Composable
fun NotificationsSection(s: AlertSettings, allowed: Boolean, scheduled: Int, onChange: (AlertSettings) -> Unit) {
    val lc = LocalLedgerColors.current
    Column(Modifier.padding(horizontal = 24.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SwitchLine("Reminders for recurring transactions",
            if (scheduled == 0) "Set a schedule on a template (Templates › ⋮ › Remind me…)." else "$scheduled template${if (scheduled == 1) " has" else "s have"} a schedule.",
            s.reminders) { onChange(s.copy(reminders = it)) }
        if (s.any && !allowed) Text("Notifications are turned off for Ledgedroid in Android's settings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        Text("Checked a few times a day, and when the app opens.", style = MaterialTheme.typography.bodySmall, color = lc.mutedInk)
    }
}

@Composable
private fun SwitchLine(title: String, detail: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = LocalLedgerColors.current.mutedInk)
        }
        Switch(checked = on, onCheckedChange = onChange)
    }
}
