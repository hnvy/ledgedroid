package app.ledgedroid.ui

import app.ledgedroid.core.AddTarget
import app.ledgedroid.core.PrefillSlot
import app.ledgedroid.core.nicknameProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Close
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import app.ledgedroid.AlertSettings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.ledgedroid.Backups
import app.ledgedroid.core.BackupSchedule
import app.ledgedroid.core.BackupSettings
import app.ledgedroid.core.AccountType
import app.ledgedroid.core.BranchColors
import app.ledgedroid.core.Journal
import java.time.format.DateTimeFormatter

private val WHEN: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")

/** Settings: account types, how the account tree looks, and where and when the journal is backed up. */
@Composable
fun SettingsScreen(
    treeStyle: TreeStyle,
    onTreeStyle: (TreeStyle) -> Unit,
    /** The journal's top-level accounts, each with a branch colour. */
    topLevels: List<String>,
    branchHues: Map<String, Float>,
    onBranchHue: (String, Float) -> Unit,
    onShuffleHues: (List<String>) -> Unit,
    ui: BackupUi,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSettings: ((BackupSettings) -> BackupSettings) -> Unit,
    onChooseFolder: () -> Unit,
    onBackUpNow: () -> Unit,
    showTimings: Boolean,
    lastSaveTimings: String?,
    onShowTimings: (Boolean) -> Unit,
    /** The open journal, for its accounts' types; null with none open. */
    journal: Journal?,
    onAccountType: (String, AccountType?) -> Unit,
    quickAdd: Boolean,
    onQuickAdd: (Boolean) -> Unit,
    quickAddDefault: Boolean,
    onQuickAddDefault: (Boolean) -> Unit,
    /** Where new transactions go: the main journal, an included file, or the date's (see AddTarget). */
    addTarget: String = AddTarget.MAIN,
    onAddTarget: (String) -> Unit = {},
    /** Whether the included files' folder is kept for writing too, to change their transactions. */
    includesWritable: Boolean = true,
    /** The calculator row above the keyboard for amounts, and quick add's ± button. */
    calculatorRow: Boolean = false,
    onCalculatorRow: (Boolean) -> Unit = {},
    quickAddSign: Boolean = false,
    onQuickAddSign: (Boolean) -> Unit = {},
    /** Warn about Syncthing conflict copies (needs the included files folder to see them). */
    syncConflictsOn: Boolean = true,
    onSyncConflictsOn: (Boolean) -> Unit = {},
    /** Adding from account pages: on or off, and where it puts the account. */
    addFromAccount: Boolean = false,
    onAddFromAccount: (Boolean) -> Unit = {},
    prefillSlot: PrefillSlot = PrefillSlot.AUTOMATIC,
    onPrefillSlot: (PrefillSlot) -> Unit = {},
    /** Account nicknames (account → nickname), and setting or removing one. */
    nicknames: Map<String, String> = emptyMap(),
    onNickname: (String, String?) -> Unit = { _, _ -> },
    /** Accounts not suggested when adding (each with its subaccounts). */
    notSuggested: Set<String> = emptySet(),
    onNotSuggested: (Set<String>) -> Unit = {},
    /** The bottom navigation bar: Accounts · Transactions · Payees · Reports one tap away. */
    bottomBar: Boolean = true,
    onBottomBar: (Boolean) -> Unit = {},
    /** Open Settings › About. */
    onAbout: () -> Unit = {},
    /** What the app opens on. */
    landing: LedgerViewModel.Landing = LedgerViewModel.Landing.ACCOUNTS,
    onLanding: (LedgerViewModel.Landing) -> Unit = {},
    /** Lightweight mode: leave out work that slows older phones down; and its parts turned off. */
    lightweight: Boolean = false,
    onLightweight: (Boolean) -> Unit = {},
    lightOff: Set<LedgerViewModel.LightPart> = emptySet(),
    onLightPart: (LedgerViewModel.LightPart, Boolean) -> Unit = { _, _ -> },
    /** Intelligent mode: hledger-iadd-like suggestions when adding. */
    intelligent: Boolean = false,
    onIntelligent: (Boolean) -> Unit = {},
    /** Its costly parts, for slower phones. */
    intelligentFuzzy: Boolean = true,
    onIntelligentFuzzy: (Boolean) -> Unit = {},
    intelligentDuplicates: Boolean = true,
    onIntelligentDuplicates: (Boolean) -> Unit = {},
    /** Quick add: the followed transaction's amounts as hints rather than text. */
    followedAmountsAsHints: Boolean = false,
    onFollowedAmountsAsHints: (Boolean) -> Unit = {},
    /** Quick add puts its defaults in the box as text, not as a hint. */
    quickAddFill: Boolean = false,
    onQuickAddFill: (Boolean) -> Unit = {},
    /** Quick add: Enter takes the only suggestion left. */
    quickAddEnterTakesOnly: Boolean = false,
    onQuickAddEnterTakesOnly: (Boolean) -> Unit = {},
    /** Share into quick add: open the patterns screen. */
    onSharePatterns: () -> Unit = {},
    sharePatternCount: Int = 0,
    /** Reminders for recurring transactions. */
    alertSettings: AlertSettings = AlertSettings(),
    notificationsAllowed: Boolean = true,
    scheduledTemplates: Int = 0,
    onAlertSettings: (AlertSettings) -> Unit = {},
    /** Included files: the folder they're read from. */
    includeFolder: String? = null,
    onChooseIncludeFolder: () -> Unit = {},
    onForgetIncludeFolder: () -> Unit = {},
) {
    LaunchedEffect(Unit) { onRefresh() }
    val lc = LocalLedgerColors.current
    val s = ui.settings
    var editingColor by remember { mutableStateOf<String?>(null) }
    // Which page: the categories (null), or one of them. Back goes up a level.
    var pageName: String? by rememberSaveable { mutableStateOf<String?>(null) }
    val page: SettingsPage? = pageName?.let { n -> SettingsPage.entries.firstOrNull { it.name == n } }
    fun go(to: SettingsPage?) { pageName = to?.name }
    val up: () -> Unit = { go(page?.parent) }
    BackHandler(enabled = page != null, onBack = up)
    Scaffold(topBar = { LedgerTopBar(page?.title ?: "Settings", if (page != null) up else onBack) }) { padding ->
        // Accounts not suggested is a long list of its own: drawn as it scrolls, not inside the page's column.
        if (page == SettingsPage.NOT_SUGGESTED) {
            NotSuggestedPage(journal, notSuggested, onNotSuggested, Modifier.padding(padding))
            return@Scaffold
        }
        if (page == SettingsPage.NICKNAMES) {
            NicknamesPage(journal, nicknames, onNickname, Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp),
        ) {

            when (page) {
                null -> {
                    // The categories, each with what's set in it now.
                    PageLink("Adding transactions",
                        listOfNotNull("Quick add".takeIf { quickAdd || quickAddDefault }, "Intelligent mode".takeIf { intelligent })
                            .joinToString(" · ").ifEmpty { "Quick add, Intelligent mode" },
                        Icons.Default.Add) { go(SettingsPage.ADDING) }
                    PageLink("Reports & display", "Opening screen, colours, account types", Icons.Default.Star) { go(SettingsPage.REPORTS) }
                    PageLink("Sharing & automation",
                        listOf(if (sharePatternCount == 0) "Share patterns" else "$sharePatternCount share pattern${if (sharePatternCount == 1) "" else "s"}",
                            if (alertSettings.reminders) "reminders on" else "reminders").joinToString(" · "),
                        Icons.Default.Share) { go(SettingsPage.SHARING) }
                    PageLink("Files & backups",
                        listOfNotNull(ui.folderName?.let { "Backups to $it" }, "included files".takeIf { includeFolder != null })
                            .joinToString(" · ").ifEmpty { "Included files, backups" },
                        Icons.Default.Lock) { go(SettingsPage.FILES) }
                    PageLink("Performance", if (lightweight) "Lightweight mode on" else "Lightweight mode", Icons.Default.Build) { go(SettingsPage.PERFORMANCE) }
                    PageLink("About Ledgedroid", "Version, links and credits", Icons.Default.Info, onClick = onAbout)
                }
                SettingsPage.ADDING -> {
                    Heading("Quick add")
                    ToggleRow(
                        "Quick add button",
                        "A small button above + that adds a transaction one prompt at a time, like hledger add: " +
                                "Tab cycles through suggestions, and templates can fill in the rest.",
                        quickAdd,
                        onQuickAdd,
                    )
                    ToggleRow(
                        "Quick add by default",
                        if (quickAdd) "+ opens quick add, and the small button the full form. So do the widget, the shortcut " +
                                "and the quick settings tile, with templates already chosen."
                        else "+ opens quick add, as do the widget, the shortcut and the quick settings tile, with templates " +
                                "already chosen. Full form in quick add switches to the form.",
                        quickAddDefault,
                        onQuickAddDefault,
                    )
                    // Quick add's own options, once it's in use.
                    if (quickAdd || quickAddDefault) {
                        ToggleRow(
                            "Enter takes the only suggestion",
                            if (quickAddEnterTakesOnly) "In quick add, when what you've typed leaves one payee, template or account, Enter uses it " +
                                    "(\"groc\" becomes expenses:food:groceries). A whole name you've typed is kept as it is."
                            else "In quick add, Enter uses what you've typed; Tab picks a suggestion.",
                            quickAddEnterTakesOnly,
                            onQuickAddEnterTakesOnly,
                        )
                        ToggleRow(
                            "Fill in quick add's defaults",
                            if (quickAddFill) "Each prompt starts with its default as text you can edit, like the form (eg a template's account)."
                            else "Each prompt shows its default as a grey hint; Enter takes it, typing replaces it.",
                            quickAddFill,
                            onQuickAddFill,
                        )
                    }

                    Heading("Intelligent mode")
                    ToggleRow(
                        "Intelligent mode",
                        "Adding works like hledger-iadd: your last transaction with the same description is followed, " +
                                "its next account and its amounts suggested until it balances; suggestions match loosely (e:f:c " +
                                "finds expenses:food:coffee), most used first; text ; comment adds a comment; and a duplicate is " +
                                "pointed out before it's added. In the form, picking a payee fills in its last accounts.",
                        intelligent,
                        onIntelligent,
                    )
                    // The parts that take the most work, to turn off on a slower phone.
                    if (intelligent) {
                        Column(Modifier.padding(start = 16.dp)) {
                            ToggleRow(
                                "Followed amounts as hints",
                                if (followedAmountsAsHints) "In quick add, the amount from the transaction being followed is a grey hint, " +
                                        "even when defaults are filled in: Enter takes it, or type the real one." +
                                        if (!quickAddFill) " (Defaults are hints anyway while Fill in quick add's defaults is off.)" else ""
                                else "In quick add, the amount from the transaction being followed is filled in like the other defaults " +
                                        "(when Fill in quick add's defaults is on).",
                                followedAmountsAsHints,
                                onFollowedAmountsAsHints,
                            )
                            Advanced(2) {
                                ToggleRow(
                                    "Loose account matching",
                                    if (intelligentFuzzy) "e:f:c or efc finds expenses:food:coffee. Turn off if typing feels slow."
                                    else "Off: suggestions have every word typed somewhere (food cof), which is quicker.",
                                    intelligentFuzzy,
                                    onIntelligentFuzzy,
                                )
                                if (lightweight && LedgerViewModel.LightPart.INTELLIGENT !in lightOff) Text(
                                    "Lightweight mode (Settings › Performance) turns both of these off for now.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LocalLedgerColors.current.mutedInk,
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                )
                                ToggleRow(
                                    "Check for duplicates",
                                    if (intelligentDuplicates) "Before adding, look through the journal for the same transaction. Turn off if it's slow with a big journal."
                                    else "Off: a transaction just like one in the journal isn't pointed out.",
                                    intelligentDuplicates,
                                    onIntelligentDuplicates,
                                )
                            }
                        }
                    }

                    // A choice only once the journal includes files; or to change one made when it did.
                    val includedFiles: List<String> = journal?.includedFiles.orEmpty()
                    if (includedFiles.isNotEmpty() || addTarget.isNotBlank()) {
                        Heading("Where they go")
                        ChoiceRow(
                            "New transactions go in",
                            if (!includesWritable) "Ledgedroid can only read the included files' folder so far: choose it again in Settings › Files & backups to add to them."
                            else if (AddTarget.isByDate(addTarget)) "The file for each one's date; if the journal doesn't include that file (yet), the main journal, and it says so."
                            else if (addTarget.isNotBlank() && addTarget !in includedFiles) "The journal doesn't include $addTarget now, so they go in the main journal."
                            else "The main journal, or a file it includes. By date picks the file from each one's date. The form can change it for one.",
                            AddTarget.label(addTarget),
                            (listOf(AddTarget.MAIN) + (if (includesWritable) AddTarget.byDate(includedFiles) + includedFiles else emptyList())).distinct()
                                .map { AddTarget.label(it) to it },
                            onAddTarget,
                        )
                    }

                    Heading("Amounts")
                    ToggleRow(
                        "Calculator row",
                        "While you type an amount, a row of − + × ÷ ( ) and the decimal mark just above the keyboard, for sums and minus signs.",
                        calculatorRow,
                        onCalculatorRow,
                    )
                    ToggleRow(
                        "Sign button in quick add",
                        "A ± next to quick add's amounts turns the sign round, of a whole sum too. (The form's amounts always have one.)",
                        quickAddSign,
                        onQuickAddSign,
                    )

                    Heading("From an account")
                    ToggleRow(
                        "Add from account pages",
                        if (addFromAccount) "A + on an account's page, and Add a transaction with this account in its long-press menu, " +
                                "start one with that account filled in."
                        else "Off: no + on account pages. On, adding from an account fills it in.",
                        addFromAccount,
                        onAddFromAccount,
                    )
                    if (addFromAccount) ChoiceRow(
                        "Puts the account in",
                        "Automatically, bank, cash and card accounts go in Account 2 (where the money came from) and the others " +
                                "(expenses, income…) in Account 1.",
                        prefillSlot.label,
                        PrefillSlot.entries.map { it.label to it },
                        onPrefillSlot,
                    )

                    Heading("Suggestions")
                    PageLink(
                        "Accounts not suggested",
                        if (notSuggested.isEmpty()) "None: every account can be suggested"
                        else notSuggested.sorted().joinToString(", ").let { if (it.length > 60) "${notSuggested.size} accounts" else it },
                    ) { go(SettingsPage.NOT_SUGGESTED) }
                    PageLink(
                        "Account nicknames",
                        if (nicknames.isEmpty()) "Short names to type for long accounts, eg short saver"
                        else nicknames.values.sorted().joinToString(", ").let { if (it.length > 60) "${nicknames.size} nicknames" else it },
                    ) { go(SettingsPage.NICKNAMES) }
                }
                SettingsPage.NOT_SUGGESTED, SettingsPage.NICKNAMES -> Unit // shown above, outside the column
                SettingsPage.REPORTS -> {
                    Heading("Opening")
                    ChoiceRow(
                        "Open on",
                        "The screen the app starts on. Back goes to Accounts; a widget, shortcut or shared text opens what it asks for.",
                        landing.label,
                        LedgerViewModel.Landing.entries.map { it.label to it },
                        onLanding,
                    )

                    ToggleRow(
                        "Bottom navigation bar",
                        if (bottomBar) "Accounts, Transactions, Payees and Reports one tap away, at the bottom. Turn off on a small " +
                                "screen to leave the room to the report (they're in the ⋮ menu then)."
                        else "Off: Payees, Saved reports and All transactions are in the ⋮ menu, leaving the room to the report.",
                        bottomBar,
                        onBottomBar,
                    )

                    Heading("Appearance")
                    ToggleRow(
                        "Colour branches",
                        "Each top-level account in its own colour, tinting its rows, with darker shades of it for the accounts below",
                        treeStyle.colors,
                    ) { v -> onTreeStyle(treeStyle.copy(colors = v)) }
                    if (treeStyle.colors) {
                        Text(
                            "Colours are picked at random, well apart from each other. Tap one to change it; long-pressing " +
                                    "an account in a report does too.",
                            style = MaterialTheme.typography.bodySmall,
                            color = lc.mutedInk,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                        )
                        if (topLevels.isEmpty()) {
                            Text(
                                "Open a journal to see its accounts here.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                            )
                        }
                        BranchColorsList(topLevels, branchHues, treeStyle.contrast, onEdit = { editingColor = it })
                        if (topLevels.size > 1) {
                            TextButton(onClick = { onShuffleHues(topLevels) }, modifier = Modifier.padding(start = 12.dp)) {
                                Text("New random colours")
                            }
                        }
                        // How strong and how varied the colours are: set once, rarely changed.
                        Advanced(2) {
                            ContrastSlider(treeStyle.contrast) { c -> onTreeStyle(treeStyle.copy(contrast = c)) }
                            ShadingSlider(
                                treeStyle.shading,
                                // The shades of the first branch, as an example.
                                exampleHue = topLevels.firstNotNullOfOrNull { branchHues[it] } ?: 210f,
                                contrast = treeStyle.contrast,
                            ) { v -> onTreeStyle(treeStyle.copy(shading = v)) }
                        }
                    }
                    ToggleRow(
                        "Amount bars",
                        "A bar under each account showing its share of the account above it",
                        treeStyle.bars,
                    ) { v -> onTreeStyle(treeStyle.copy(bars = v)) }

                    PageLink("Account types", "Which accounts are assets, liabilities, income, expenses…, for the reports") { go(SettingsPage.ACCOUNT_TYPES) }
                }
                SettingsPage.ACCOUNT_TYPES -> {
                    AccountTypesSection(journal, onAccountType)
                }
                SettingsPage.SHARING -> {
                    Heading("Sharing")
                    Row(
                        Modifier.fillMaxWidth().clickable(onClick = onSharePatterns).padding(horizontal = 24.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f).padding(end = 16.dp)) {
                            Text("Share patterns", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Share a bank message or a note to Ledgedroid to start quick add with it filled in. " +
                                        if (sharePatternCount == 0) "Add patterns of your own to read other wording."
                                        else "$sharePatternCount pattern${if (sharePatternCount == 1) "" else "s"} of your own.",
                                style = MaterialTheme.typography.bodySmall, color = LocalLedgerColors.current.mutedInk,
                            )
                        }
                        Text("Patterns…", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }

                    Heading("Reminders")
                    NotificationsSection(alertSettings, notificationsAllowed, scheduledTemplates, onAlertSettings)
                }
                SettingsPage.FILES -> {
                    Heading("Included files")
                    IncludedFilesSection(includeFolder, includesWritable, journal?.includedFiles.orEmpty(),
                        journal?.warnings?.any { it.message.contains("include directive") } == true || journal?.includedFiles?.isNotEmpty() == true,
                        onChooseIncludeFolder, onForgetIncludeFolder)

                    ToggleRow(
                        "Warn about Syncthing conflicts",
                        if (!syncConflictsOn) "Off: conflict copies Syncthing makes when the journal is changed on two devices before syncing aren't " +
                                "pointed out, and Accounts doesn't say when the file was last updated."
                        else if (includeFolder == null) "Accounts says when the file was last updated. To see conflict copies next to it, it needs the " +
                                "journal's folder, chosen above."
                        else "When Syncthing has saved a conflict copy next to the journal or an included file, a bar on Accounts says so, " +
                                "with what to do; it also says when the file was last updated. Only file names and times are read.",
                        syncConflictsOn,
                        onSyncConflictsOn,
                    )

                    Heading("Backups")
                    Text(
                        "Copies of the journal are saved next to it, named like ${ui.journalName ?: "ledger.journal"}.2026-10-27_193012.bak. " +
                                "If saving a change ever fails, the journal is put back as it was either way.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = lc.mutedInk,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                    )

                    if (ui.journalName == null) {
                        Text(
                            if (ui.noJournal) "Open your journal from the menu to set up backups."
                            else "Open your journal from the menu (not with Open with) to set up backups.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        )
                    } else {
                        // Folder
                        Column(
                            Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Backup folder", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                ui.folderName?.let { "$it. Backups are saved here." }
                                    ?: "Not chosen. Android only lets Ledgedroid create files in a folder you choose, so choose the folder that contains ${ui.journalName}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ui.folderName == null) MaterialTheme.colorScheme.error else lc.mutedInk,
                            )
                            OutlinedButton(onClick = onChooseFolder) { Text(if (ui.folderName == null) "Choose folder" else "Change folder") }
                        }

                        ChoiceRow(
                            title = "Back up regularly",
                            detail = "Checked in the background a few times a day, and when you open the app",
                            value = s.schedule.label,
                            choices = BackupSchedule.entries.map { it.label to it },
                        ) { v -> onSettings { it.copy(schedule = v) } }
                        ToggleRow(
                            "Back up before each change",
                            "Before adding, editing or deleting a transaction in the app",
                            s.beforeChange,
                        ) { v -> onSettings { it.copy(beforeChange = v) } }
                        Advanced(2) {
                            ToggleRow(
                                "Skip if unchanged",
                                "Don't save a new backup when the journal is the same as the latest one",
                                s.skipUnchanged,
                            ) { v -> onSettings { it.copy(skipUnchanged = v) } }
                            ChoiceRow(
                                title = "Backups to keep",
                                detail = "Older backups are deleted. Only files named like the example above are ever deleted.",
                                value = keepLabel(s.keep),
                                choices = BackupSettings.KEEP_CHOICES.map { keepLabel(it) to it },
                            ) { v -> onSettings { it.copy(keep = v) } }
                        }

                        Column(
                            Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val last = ui.lastBackupAt?.let { "Last backup or check: ${Backups.formatTime(it).format(WHEN)}" }
                                ?: "No backups yet"
                            Text(last, style = MaterialTheme.typography.bodySmall, color = lc.mutedInk)
                            ui.lastError?.let {
                                Text(
                                    "The last backup failed: $it",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            if (s.enabled && ui.folderName == null) {
                                Text(
                                    "Backups are turned on but won't be made until you choose a folder.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            Button(onClick = onBackUpNow, enabled = ui.folderName != null && !ui.busy) { Text("Back up now") }
                        }

                        if (ui.backups.isNotEmpty()) Folded("Show backups (${ui.backups.size})", "Hide backups") {
                            ui.backups.asReversed().forEach { b ->
                                Text(
                                    b.time?.format(WHEN) ?: b.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                "To restore one, copy it over the journal with a file manager, or open it here with Open journal file.",
                                style = MaterialTheme.typography.bodySmall,
                                color = lc.mutedInk,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                SettingsPage.PERFORMANCE -> {
                    Heading("Lightweight mode")
                    ToggleRow(
                        "Lightweight mode",
                        if (lightweight) "On: faster on older phones, leaving out the parts below that are ticked. Each can be turned off."
                        else "Leave out the work that slows older phones down, chiefly when adding and editing transactions. " +
                                "Each part can be chosen once it's on.",
                        lightweight,
                        onLightweight,
                    )
                    // Each part on its own, while Lightweight mode is on.
                    if (lightweight) {
                        Column(Modifier.padding(start = 16.dp)) {
                            LedgerViewModel.LightPart.entries.forEach { part ->
                                ToggleRow(part.label, part.detail, part !in lightOff) { on -> onLightPart(part, on) }
                            }
                        }
                    }

                    Advanced(1) {
                        ToggleRow(
                            "Show how long saving takes",
                            "Adds the time to the message after each save, to find out what's slow on this phone",
                            showTimings,
                            onShowTimings,
                        )
                        lastSaveTimings?.let {
                            Text(
                                "Last save: $it",
                                style = MaterialTheme.typography.bodySmall,
                                color = lc.mutedInk,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
    editingColor?.let { name ->
        HuePickerDialog(
            name = name,
            initial = branchHues[name] ?: BranchColors.pickHue(branchHues.values),
            others = branchHues.filterKeys { it != name }.values,
            contrast = treeStyle.contrast,
            shading = treeStyle.shading,
            onDismiss = { editingColor = null },
            onPick = { h -> editingColor = null; onBranchHue(name, h) },
        )
    }
}

private fun keepLabel(n: Int) = if (n == 0) "All" else "$n"

/** Settings' pages: the categories, and Account types within Reports & display. */
enum class SettingsPage(val title: String, val parent: SettingsPage? = null) {
    ADDING("Adding transactions"),
    NOT_SUGGESTED("Accounts not suggested", ADDING),
    NICKNAMES("Account nicknames", ADDING),
    REPORTS("Reports & display"),
    ACCOUNT_TYPES("Account types", REPORTS),
    SHARING("Sharing & automation"),
    FILES("Files & backups"),
    PERFORMANCE("Performance"),
}

/**
 * Settings › Adding transactions › Accounts not suggested: every account with a box to tick, ticked meaning
 * it (and the accounts under it) isn't suggested when adding. A tap ticks or unticks it, so there's nothing to
 * type; a filter at the top (applied with Enter, which also puts the keyboard away) narrows a long list.
 * Ticked accounts come first; accounts under a ticked one show ticked and greyed, as they're left out with it.
 */
@Composable
private fun NotSuggestedPage(journal: Journal?, notSuggested: Set<String>, onChange: (Set<String>) -> Unit, modifier: Modifier = Modifier) {
    val lc = LocalLedgerColors.current
    var filter: String by remember { mutableStateOf("") }
    // Declared accounts first, then the others used in the journal.
    val candidates: List<String> = remember(journal) {
        val declared = journal?.declaredAccounts.orEmpty()
        val used = journal?.transactions.orEmpty().flatMap { t -> t.postings.map { it.account } }.distinct().sorted()
        (declared + used).distinct()
    }
    val f = filter.trim().lowercase()
    fun shown(a: String) = f.isEmpty() || a.lowercase().contains(f)
    // Ticked ones, those no longer in the journal included, so they can be unticked.
    val ticked: List<String> = notSuggested.sorted().filter(::shown)
    val others: List<String> = candidates.filter { it !in notSuggested && shown(it) }
    fun under(a: String): String? = notSuggested.firstOrNull { h -> a.startsWith("$h:") }
    LazyColumn(modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item(key = "about") {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Tick the accounts to leave out of the suggestions in the form and quick add, with the accounts under them: " +
                            "closed accounts, opening balances and the like. Typed in full, they're still taken.",
                    style = MaterialTheme.typography.bodySmall, color = lc.mutedInk,
                )
                FilterField(applied = filter, onApply = { filter = it }, placeholder = "Find an account", modifier = Modifier.fillMaxWidth())
                if (journal == null) Text("Open a journal to choose from its accounts.", style = MaterialTheme.typography.bodySmall, color = lc.mutedInk)
            }
        }
        item(key = "h:ticked") { Heading("Not suggested (${notSuggested.size})") }
        if (ticked.isEmpty()) item(key = "none") {
            Text(
                if (notSuggested.isEmpty()) "None: every account can be suggested." else "None match the filter.",
                style = MaterialTheme.typography.bodyMedium, color = lc.mutedInk,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
        items(ticked, key = { "t:$it" }) { a ->
            AccountTickRow(a, ticked = true, note = if (a !in candidates && journal != null) "Not in the journal now" else null) { onChange(notSuggested - a) }
        }
        item(key = "h:others") { Heading("Suggested") }
        items(others, key = { "o:$it" }) { a ->
            val parent = under(a)
            AccountTickRow(a, ticked = parent != null, note = parent?.let { "Under $it, so left out with it" }, enabled = parent == null) {
                onChange(notSuggested + a)
            }
        }
    }
}

/**
 * Settings › Adding transactions › Account nicknames: every account, those with a nickname first; tapping one
 * opens a small dialog to set, change or remove its nickname. A filter at the top narrows a long list.
 */
@Composable
private fun NicknamesPage(journal: Journal?, nicknames: Map<String, String>, onNickname: (String, String?) -> Unit, modifier: Modifier = Modifier) {
    val lc = LocalLedgerColors.current
    var filter: String by remember { mutableStateOf("") }
    var editing: String? by remember { mutableStateOf<String?>(null) }
    val candidates: List<String> = remember(journal) {
        val declared = journal?.declaredAccounts.orEmpty()
        val used = journal?.transactions.orEmpty().flatMap { t -> t.postings.map { it.account } }.distinct().sorted()
        (declared + used).distinct()
    }
    val f = filter.trim().lowercase()
    fun shown(a: String) = f.isEmpty() || a.lowercase().contains(f) || nicknames[a]?.lowercase()?.contains(f) == true
    // With a nickname (those no longer in the journal included, so they can be removed), then the rest.
    val named: List<String> = nicknames.keys.sorted().filter(::shown)
    val others: List<String> = candidates.filter { it !in nicknames && shown(it) }
    LazyColumn(modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item(key = "about") {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Give a long account a short name to type when adding, eg short saver for assets:bank:saving:restricted. " +
                            "It's suggested as you type, and becomes the account when you move on; the journal always gets the full name.",
                    style = MaterialTheme.typography.bodySmall, color = lc.mutedInk,
                )
                FilterField(applied = filter, onApply = { filter = it }, placeholder = "Find an account or nickname", modifier = Modifier.fillMaxWidth())
                if (journal == null) Text("Open a journal to choose from its accounts.", style = MaterialTheme.typography.bodySmall, color = lc.mutedInk)
            }
        }
        item(key = "h:named") { Heading("With a nickname (${nicknames.size})") }
        if (named.isEmpty()) item(key = "none") {
            Text(
                if (nicknames.isEmpty()) "None yet: tap an account below to give it one." else "None match the filter.",
                style = MaterialTheme.typography.bodyMedium, color = lc.mutedInk,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
        items(named, key = { "n:$it" }) { a ->
            NicknameRow(a, nicknames[a], note = if (a !in candidates && journal != null) "Not in the journal now" else null) { editing = a }
        }
        item(key = "h:others") { Heading("Other accounts") }
        items(others, key = { "o:$it" }) { a -> NicknameRow(a, null, null) { editing = a } }
    }
    editing?.let { account ->
        NicknameDialog(account, nicknames[account], nicknames, candidates,
            onSave = { onNickname(account, it); editing = null },
            onDismiss = { editing = null })
    }
}

/** An account and its nickname, if it has one: tapping it opens the nickname dialog. */
@Composable
private fun NicknameRow(account: String, nickname: String?, note: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(nickname ?: account, style = MaterialTheme.typography.bodyLarge)
            if (nickname != null) Text(account, style = MaterialTheme.typography.bodySmall, color = LocalLedgerColors.current.mutedInk)
            note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LocalLedgerColors.current.mutedInk) }
        }
        Text(if (nickname == null) "Add" else "Change", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

/** Set, change or remove [account]'s nickname, saying what's wrong with one that can't be. */
@Composable
private fun NicknameDialog(
    account: String,
    current: String?,
    nicknames: Map<String, String>,
    accounts: List<String>,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var text: String by remember { mutableStateOf(current.orEmpty()) }
    val problem: String? = if (text.isBlank()) null else nicknameProblem(text, account, nicknames, accounts)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (current == null) "Nickname" else "Change nickname") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(account, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Nickname, eg short saver") },
                    singleLine = true,
                    isError = problem != null,
                    supportingText = problem?.let { p -> { Text(p) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }, enabled = text.isNotBlank() && problem == null) { Text("Save") } },
        dismissButton = {
            Row {
                if (current != null) TextButton(onClick = { onSave(null) }) { Text("Remove") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

/** An account with a tick box: tapping the row ticks or unticks it, unless it's [enabled] false (ticked by its parent). */
@Composable
private fun AccountTickRow(account: String, ticked: Boolean, note: String?, enabled: Boolean = true, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onToggle).padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = ticked, onCheckedChange = null, enabled = enabled)
        Column(Modifier.weight(1f).padding(start = 8.dp, top = 8.dp, bottom = 8.dp)) {
            Text(account, style = MaterialTheme.typography.bodyLarge, color = if (enabled) MaterialTheme.colorScheme.onSurface else LocalLedgerColors.current.mutedInk)
            note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LocalLedgerColors.current.mutedInk) }
        }
    }
}

/** A row that opens a page (or the About screen): a title, what's set there now, and an icon. */
@Composable
private fun PageLink(title: String, summary: String, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = LocalLedgerColors.current.mutedInk)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = LocalLedgerColors.current.mutedInk)
    }
}

/** Rarely changed options, folded away until asked for: "Advanced ([count])". */
@Composable
private fun Advanced(count: Int, content: @Composable () -> Unit) =
    Folded("Advanced ($count)", "Hide advanced", content)

/** Something folded away behind a link, which opens and closes it in place. */
@Composable
private fun Folded(show: String, hide: String, content: @Composable () -> Unit) {
    var open: Boolean by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = !open }, modifier = Modifier.padding(start = 12.dp)) {
        Text(if (open) hide else show)
    }
    if (open) content()
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 4.dp)
    )
}

@Composable
private fun ToggleRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = LocalLedgerColors.current.mutedInk)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun <T> ChoiceRow(
    title: String,
    detail: String,
    value: String,
    choices: List<Pair<String, T>>,
    onPick: (T) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = LocalLedgerColors.current.mutedInk)
        }
        Box {
            TextButton(onClick = { open = true }) { Text(value) }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                choices.forEach { (label, v) ->
                    DropdownMenuItem(text = { Text(label) }, onClick = { open = false; onPick(v) })
                }
            }
        }
    }
}

/**
 * How different the branch colours are: towards Subtle they're neighbouring, softer colours; towards Stark
 * they're spread round the whole colour wheel and vivid. Colours move smoothly as it's dragged.
 */
@Composable
private fun ContrastSlider(value: Float, onChange: (Float) -> Unit) {
    val lc = LocalLedgerColors.current
    Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
        Text("Colour contrast", style = MaterialTheme.typography.bodyLarge)
        Text(
            "How different the colours are from each other",
            style = MaterialTheme.typography.bodySmall,
            color = lc.mutedInk,
        )
        Slider(value = value, onValueChange = onChange, valueRange = 0f..1f)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Subtle", style = MaterialTheme.typography.labelMedium, color = lc.mutedInk)
            Text("Stark", style = MaterialTheme.typography.labelMedium, color = lc.mutedInk)
        }
    }
}

/** How much darker sub-levels' colours get, with the five shades of one branch as an example. */
@Composable
private fun ShadingSlider(value: Float, exampleHue: Float, contrast: Float, onChange: (Float) -> Unit) {
    val lc = LocalLedgerColors.current
    Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
        Text("Sub-level shading", style = MaterialTheme.typography.bodyLarge)
        Text(
            "How much darker each level below a top-level account gets",
            style = MaterialTheme.typography.bodySmall,
            color = lc.mutedInk,
        )
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (depth in 0..4) {
                Swatch(androidx.compose.ui.graphics.Color(BranchColors.argb(exampleHue, lc.dark, depth, contrast, value)), 24.dp)
            }
        }
        Slider(value = value, onValueChange = onChange, valueRange = 0f..1f)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Same as top level", style = MaterialTheme.typography.labelMedium, color = lc.mutedInk)
            Text("Much darker", style = MaterialTheme.typography.labelMedium, color = lc.mutedInk)
        }
    }
}
