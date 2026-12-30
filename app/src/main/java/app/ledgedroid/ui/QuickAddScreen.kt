package app.ledgedroid.ui

import app.ledgedroid.core.AddTarget
import app.ledgedroid.core.AmountKeys
import app.ledgedroid.core.Transaction
import app.ledgedroid.core.Journal
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Edit
import app.ledgedroid.core.QuickAnswer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.ledgedroid.core.AmountLayout
import app.ledgedroid.core.Entry
import app.ledgedroid.core.EntrySuggestions
import app.ledgedroid.core.QuickAdd
import app.ledgedroid.core.QuickAddState
import app.ledgedroid.core.QuickHints
import app.ledgedroid.core.QuickCompletion
import app.ledgedroid.core.QuickPrompt
import app.ledgedroid.core.QuickResult
import app.ledgedroid.core.QuickStep
import app.ledgedroid.core.Styles
import app.ledgedroid.core.Template
import app.ledgedroid.core.TransactionDraft
import java.time.LocalDate

/** Changing an earlier answer in quick add: how it all was, the answers after it, and which is being changed. */
private data class Editing(val before: QuickAddState, val later: List<QuickAnswer>, val label: String)

/**
 * Quick add: a transaction one prompt at a time, like hledger add. The answers so far are listed at the top,
 * and the prompt sits just above the keyboard with its suggestions right above it, so they're never hidden.
 *
 * Tab cycles through the suggestions as in vim (Shift+Tab goes back; past the last one comes back to what
 * was typed); the ⇥ and ⇤ keys beside the field do the same on a phone keyboard. Enter answers, taking the
 * prompt's default when nothing's typed. Back goes to the previous prompt.
 */
@Composable
fun QuickAddScreen(
    styles: Styles,
    suggestions: EntrySuggestions?,
    templates: List<Template>,
    journalName: String,
    declaredPayeesOnly: Boolean,
    amountLayout: AmountLayout,
    saveState: SaveState,
    addedInSession: Int,
    startDate: LocalDate,
    /** Start with this template already chosen (from the widget or the Templates screen). */
    startTemplate: Template? = null,
    /** What was picked out of shared text, as the first prompts' defaults; and the text, to show. */
    startHints: QuickHints = QuickHints(),
    /** Put each prompt's default in the box as text to edit, like the form, instead of as a grey hint. */
    fillDefaults: Boolean = false,
    /** Intelligent mode (see Intelligent): follows similar transactions, iadd's matching, duplicates. */
    intelligent: Boolean = false,
    journal: Journal? = null,
    /** Its costly parts, which can be turned off for slower phones. */
    fuzzy: Boolean = true,
    checkDuplicates: Boolean = true,
    /** Intelligent: the followed transaction's amounts stay hints, not filled in as text. */
    followedAmountsAsHints: Boolean = false,
    /** The ".00" setting: whole amounts written with the commodity's usual decimals. */
    padDecimals: Boolean = true,
    /** Enter takes the only suggestion left, at the payee and account prompts. */
    enterTakesOnly: Boolean = false,
    /** At an amount prompt: the calculator row above the keyboard, and ± to turn the amount's sign round. */
    calculatorRow: Boolean = false,
    signButton: Boolean = false,
    /** Where a transaction of a date goes, to say before adding it; null when it's simply the main journal. */
    destinationFor: (LocalDate) -> AddTarget.Destination? = { null },
    sharedText: String? = null,
    onSave: (TransactionDraft, Boolean) -> Unit,
    onToForm: (TransactionDraft) -> Unit,
    onClose: () -> Unit,
) {
    val lc = LocalLedgerColors.current
    val engine: QuickAdd = remember(styles, suggestions, templates, declaredPayeesOnly, intelligent, journal, padDecimals, fuzzy, checkDuplicates, followedAmountsAsHints) {
        QuickAdd(styles, suggestions, templates, LocalDate.now(), declaredPayeesOnly, journal, intelligent, padDecimals, fuzzy, checkDuplicates,
            followedAmountsAsHints)
    }
    var state: QuickAddState by remember {
        mutableStateOf(startTemplate?.let { engine.startWith(it, startDate, startHints) } ?: engine.start(startDate, startHints))
    }
    /** The text a prompt starts with: its default when filling them in, except the date (always a hint) and the last look. */
    fun startText(s: QuickAddState): String {
        if (!fillDefaults || s.step == QuickStep.Confirm || s.step == QuickStep.Date) return ""
        // A default that stays a hint (Intelligent mode's followed amounts, if so set): Enter still takes it.
        val p = engine.prompt(s)
        return if (p.hintOnly) "" else p.default.orEmpty()
    }
    var field: TextFieldValue by remember { startText(state).let { mutableStateOf(TextFieldValue(it, TextRange(it.length))) } }
    // What was typed before Tab, and which suggestion Tab is on (-1: none, the typed text).
    var stem: String by remember { mutableStateOf(startText(state)) }
    var cycle: Int by remember { mutableIntStateOf(-1) }
    var problem: String? by remember { mutableStateOf<String?>(null) }
    // Changing an earlier answer: how it all was (to cancel), and the answers after it, to put back.
    var editing: Editing? by remember { mutableStateOf<Editing?>(null) }
    val completions: List<QuickCompletion> = remember(state, stem) { engine.completions(state, stem) }
    val prompt: QuickPrompt = engine.prompt(state)
    // Intelligent mode's duplicate check: worked out once for each transaction, not each time the screen is drawn.
    val duplicate: Transaction? = remember(state, engine) { engine.duplicate(state) }
    // The one suggestion Enter will take, if that's on and only one is left (not while Tab is choosing).
    val sole: QuickCompletion? = remember(state, engine, field.text, enterTakesOnly, cycle) {
        if (enterTakesOnly && cycle < 0) engine.soleCompletion(state, field.text) else null
    }
    val focus = remember { FocusRequester() }
    val list = rememberLazyListState()
    val saving = saveState == SaveState.Saving

    fun setText(t: String) {
        field = TextFieldValue(t, TextRange(t.length))
    }

    /** Text put in by a button (± or the calculator row), as if it had been typed. */
    fun typedByButton(v: TextFieldValue) {
        field = v
        stem = v.text
        cycle = -1
        problem = null
    }

    fun go(next: QuickAddState) {
        state = next
        val text = startText(next)
        stem = text
        cycle = -1
        problem = null
        setText(text)
    }

    /** Tab (or Shift+Tab): the next (or previous) suggestion, coming back round to what was typed. */
    fun tab(step: Int) {
        if (completions.isEmpty()) return
        val n = completions.size + 1                       // the suggestions, and what was typed
        cycle = ((cycle + 1 + step) % n + n) % n - 1
        setText(if (cycle < 0) stem else completions[cycle].value)
    }

    fun pick(i: Int) {
        cycle = i
        setText(completions[i].value)
    }

    /** Show [a] in the box at [s]'s prompt, as the answer being changed, its suggestion picked again. */
    fun showAnswer(s: QuickAddState, a: QuickAnswer) {
        state = s
        val text = a.text.ifEmpty { startText(s) }
        stem = text
        cycle = a.chosen?.let { c -> engine.completions(s, text).indexOf(c) } ?: -1
        setText(text)
    }

    /**
     * Tap an answer above to change it: back to its prompt with what was given, the later answers kept to
     * put back once it's changed. While changing one, tapping another starts again from how it all was.
     */
    fun change(logIndex: Int) {
        if (saving) return
        val base = editing?.before ?: state
        val r = engine.rewind(base, logIndex) ?: return
        editing = Editing(before = base, later = r.later, label = base.log[logIndex].first)
        problem = null
        showAnswer(r.state, r.answer)
    }

    fun answer() {
        if (saving) return
        // The only suggestion left, when Enter takes it; else what's typed, or the suggestion Tab is on.
        val r = if (sole != null) engine.submit(state, sole.value, sole)
        else engine.submit(state, field.text, completions.getOrNull(cycle))
        when (r) {
            is QuickResult.Next -> {
                val e = editing
                if (e == null) go(r.state)
                else {
                    // Put the later answers back; stop at one that no longer fits, to change that too.
                    val back = engine.replay(r.state, e.later)
                    go(back.state)
                    val stopped = back.stopped
                    if (stopped == null) editing = null
                    else {
                        editing = e.copy(later = back.later, label = engine.prompt(back.state).label)
                        showAnswer(back.state, stopped)
                        problem = back.problem
                    }
                }
            }
            is QuickResult.Problem -> problem = r.message
            is QuickResult.Done -> onSave(r.draft, false)
        }
    }

    val back = {
        val e = editing
        if (e != null) {
            // Cancel the change: everything as it was.
            editing = null
            go(e.before)
        } else {
            val previous = engine.back(state)
            if (previous != null) go(previous) else onClose()
        }
    }
    BackHandler(onBack = back)

    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    // Keep the latest answer in view.
    LaunchedEffect(state.log.size, state.step) {
        val last = state.log.size + (if (state.step == QuickStep.Confirm) 1 else 0)
        if (last > 0) list.animateScrollToItem(last - 1)
    }

    Scaffold(
        topBar = {
            LedgerTopBar(
                title = if (addedInSession > 0) "Quick add (${addedInSession + 1})" else "Quick add",
                subtitle = journalName,
                onBack = onClose,
                backIcon = Icons.Default.Close,
                backLabel = "Close",
                actions = {
                    TextButton(onClick = { onToForm(state.draft) }) { Text("Full form") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxSize(),
        ) {
            // The answers so far, and at the end the transaction as it will be added.
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                state = list,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (sharedText != null) item {
                    Text(
                        "Shared: " + sharedText.replace('\n', ' ').take(240),
                        style = MaterialTheme.typography.bodySmall,
                        color = lc.mutedInk,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                // The answers so far: tap one to change it.
                itemsIndexed(state.log) { i, line: Pair<String, String> ->
                    val (label, value) = line
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !saving, onClickLabel = "Change $label") { change(i) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = lc.mutedInk,
                            modifier = Modifier.width(96.dp),
                        )
                        Text(
                            value,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Default.Edit, contentDescription = null, tint = lc.mutedInk, modifier = Modifier.size(16.dp))
                    }
                }
                editing?.let { e ->
                    item {
                        Text(
                            "Changing ${e.label}. " + when (val n = e.later.size) {
                                0 -> "Enter keeps the change."
                                1 -> "Enter puts your 1 later answer back."
                                else -> "Enter puts your $n later answers back."
                            } + " Cancel edit leaves it all as it was.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                // Intelligent: the earlier transaction being followed, while choosing accounts and amounts.
                val followed = state.reference
                if (followed != null && (state.step is QuickStep.Account || state.step is QuickStep.Amount)) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text("Following ${followed.date} ${followed.description}", style = MaterialTheme.typography.labelMedium, color = lc.mutedInk)
                                followed.postings.filter { !it.generated }.forEach { p ->
                                    Row {
                                        Text(p.account, Modifier.weight(1f), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(styles.format(p.amount.commodity, p.amount.quantity), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
                if (state.step == QuickStep.Confirm) {
                    destinationFor(state.draft.date)?.let { to ->
                        item {
                            Text(
                                "Goes in ${to.text}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (to.missing != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                    duplicate?.let { d ->
                        item {
                            Text(
                                "This looks like a duplicate: ${d.date} ${d.description} is already in the journal with the same postings.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        ) {
                            Text(
                                Entry.render(state.draft, styles, layout = amountLayout),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                softWrap = false,
                                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(12.dp),
                            )
                        }
                    }
                }
            }

            Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    // Suggestions just above the field, the one Tab is on highlighted, like vim's menu.
                    if (completions.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            completions.forEachIndexed { i, c ->
                                FilterChip(
                                    selected = i == cycle || (cycle < 0 && c == sole),
                                    onClick = { pick(i) },
                                    label = {
                                        Text(
                                            if (c.template != null) "${c.value} · template" else c.value,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                        }
                    }
                    // What a sum typed as an amount comes to.
                    engine.amountPreview(state, field.text)?.let {
                        Text(it, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, color = lc.mutedInk)
                    }
                    val shownProblem = problem ?: (saveState as? SaveState.Failed)?.message
                    if (shownProblem != null) {
                        Text(
                            shownProblem,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(vertical = 2.dp),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // The amount's sign: of what's typed. With nothing typed, a minus to type after (and again to
                        // take it away); the suggested amount stays a hint.
                        if (signButton && state.step is QuickStep.Amount) {
                            TextButton(
                                onClick = {
                                    val typed: String = field.text
                                    val t: String = AmountKeys.flip(typed)
                                    typedByButton(TextFieldValue(t, TextRange(t.length)))
                                },
                                enabled = !saving,
                            ) { Text("±", style = MaterialTheme.typography.titleLarge) }
                        }
                        OutlinedTextField(
                            value = field,
                            onValueChange = { v ->
                                if (v.text != field.text) {
                                    stem = v.text
                                    cycle = -1
                                    problem = null
                                }
                                field = v
                            },
                            label = { Text(prompt.label) },
                            placeholder = prompt.default?.let { d -> { Text(d, fontFamily = FontFamily.Monospace) } },
                            singleLine = true,
                            enabled = !saving,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                            keyboardOptions = KeyboardOptions(
                                capitalization = if (state.step == QuickStep.Payee) KeyboardCapitalization.Words else KeyboardCapitalization.None,
                                // Plain text keys even for amounts, which can have a currency: $4.50, 4.50 EUR.
                                keyboardType = KeyboardType.Text,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { answer() }),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focus)
                                .onPreviewKeyEvent { e ->
                                    if (e.type == KeyEventType.KeyDown && e.key == Key.Tab) {
                                        tab(if (e.isShiftPressed) -1 else 1); true
                                    } else false
                                },
                        )
                        // Tab keys for phone keyboards, which have none.
                        TextButton(onClick = { tab(-1) }, enabled = completions.isNotEmpty()) { Text("⇤") }
                        TextButton(onClick = { tab(1) }, enabled = completions.isNotEmpty()) { Text("⇥") }
                    }
                    Text(
                        sole?.let { "Enter takes ${it.value}" + if (it.template != null) " (template)" else "" }
                            ?: (prompt.hint + (prompt.default?.let { " · Enter for $it" } ?: "")),
                        style = MaterialTheme.typography.bodySmall,
                        color = lc.mutedInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(onClick = back, enabled = !saving) {
                            Text(if (editing != null) "Cancel edit" else if (state.previous == null) "Cancel" else "Back")
                        }
                        Spacer(Modifier.weight(1f))
                        if (state.step == QuickStep.Confirm) {
                            FilledTonalButton(onClick = { onSave(state.draft, true) }, enabled = !saving) {
                                Icon(DoneAllIcon, contentDescription = null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add, next")
                            }
                        }
                        Button(onClick = { answer() }, enabled = !saving) {
                            if (state.step == QuickStep.Confirm) {
                                Icon(Icons.Default.Check, contentDescription = null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add")
                            } else Text("Enter")
                        }
                    }
                }
            }
            // Just above the keyboard, at an amount prompt.
            if (calculatorRow && state.step is QuickStep.Amount) CalculatorRow(
                decimalMark = styles.styleFor(suggestions?.defaultCommodity.orEmpty()).decimalMark,
                onKey = { key -> if (!saving) typedByButton(withKey(field, key)) },
            )
        }
    }
}
