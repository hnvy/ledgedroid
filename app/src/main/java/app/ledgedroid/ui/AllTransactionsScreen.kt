package app.ledgedroid.ui

import java.time.format.DateTimeFormatter
import java.time.YearMonth
import java.time.LocalDate
import app.ledgedroid.core.TransactionPages
import app.ledgedroid.core.Transaction
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.ledgedroid.core.Journal
import app.ledgedroid.core.TransactionOrder

/**
 * All transactions: every transaction in the journal, newest first (or oldest, or as written), with the
 * search language to filter them, loaded a page at a time: as many at a time as chosen, and Load more for
 * the next. Each page carries on where the last stopped, so nothing is gone through twice, and only what
 * has been loaded is kept.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AllTransactionsScreen(
    journal: Journal?,
    ui: LedgerViewModel.AllTransactionsUi,
    onFilter: (String) -> Unit,
    onOrder: (TransactionOrder) -> Unit,
    onPageSize: (Int) -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: (Int) -> Unit,
    onScroll: (Int) -> Unit,
    onOpenTransaction: (Int) -> Unit,
    onBack: () -> Unit,
    /** Go to a date (from a month heading or the top bar's calendar), and that the list has scrolled there. */
    onJump: (LocalDate) -> Unit = {},
    onJumped: () -> Unit = {},
    /** Shown as a tab of the bottom navigation bar: no back arrow (Back goes to Accounts). */
    isTab: Boolean = false,
) {
    val lc = LocalLedgerColors.current
    // Where the list was, after opening a transaction and coming back. The first item is the controls.
    val list = rememberLazyListState(initialFirstVisibleItemIndex = ui.scroll)
    DisposableEffect(Unit) { onDispose { onScroll(list.firstVisibleItemIndex) } }
    // The journal changed (an edit, a reload): load again, as many as were loaded, so nothing shown is stale.
    LaunchedEffect(journal) {
        if (journal != null && ui.journal != null && journal !== ui.journal) onRefresh(ui.items.size)
    }

    // The transactions in runs of the same month, each under a heading that stays at the top while it's passed.
    val months: List<Pair<YearMonth, List<Transaction>>> = remember(ui.items) { TransactionPages.byMonth(ui.items) }
    var picking: LocalDate? by remember { mutableStateOf<LocalDate?>(null) }
    val headingPx: Int = with(LocalDensity.current) { MONTH_HEADING_HEIGHT.roundToPx() }
    // Gone to a date: scroll to it, just under its month's heading. The controls come first, then the headings
    // before it count too.
    LaunchedEffect(ui.jumpTo, months) {
        val to: Int = ui.jumpTo ?: return@LaunchedEffect
        var before = 0
        var headings = 0
        for ((_, ts) in months) {
            headings++
            if (to < before + ts.size) break
            before += ts.size
        }
        list.scrollToItem(1 + headings + to, -headingPx)
        onJumped()
    }

    Scaffold(topBar = {
        LedgerTopBar(
            "All transactions", onBack.takeUnless { isTab }, subtitle = if (ui.total > 0) "${ui.total} in the journal" else null,
            actions = {
                if (ui.items.isNotEmpty()) IconButton(onClick = { picking = ui.items.first().date }) {
                    Icon(Icons.Default.DateRange, contentDescription = "Go to a date")
                }
            },
        )
    }) { padding ->
        val styles = (journal ?: ui.journal)?.styles
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (ui.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 32.dp)) {
                item(key = "controls") {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Filtered when Enter (or ✓) is pressed, not while typing.
                        FilterField(
                            applied = ui.filter,
                            onApply = onFilter,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = "Filter: words, acct:, payee:, amt:>50, date:2026-10, tag:…",
                            message = ui.error,
                            isError = ui.error != null,
                        )
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            TransactionOrder.entries.forEachIndexed { i, o ->
                                SegmentedButton(
                                    selected = ui.order == o,
                                    onClick = { onOrder(o) },
                                    shape = SegmentedButtonDefaults.itemShape(i, TransactionOrder.entries.size),
                                    icon = {},
                                ) { Text(o.label, maxLines = 1) }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("At a time:", style = MaterialTheme.typography.labelLarge, color = lc.mutedInk)
                            LedgerViewModel.TX_PAGE_SIZES.forEach { n ->
                                FilterChip(selected = ui.pageSize == n, onClick = { onPageSize(n) }, label = { Text("$n") })
                            }
                        }
                        Text(
                            when {
                                ui.error != null -> ""
                                ui.filter.isBlank() -> "Showing ${ui.items.size} of ${ui.total}"
                                ui.items.isEmpty() && !ui.loading -> "No transactions match."
                                ui.next != null -> "${ui.items.size} shown · more below"
                                else -> "${ui.items.size} match"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = lc.mutedInk,
                        )
                    }
                }
                if (styles != null) {
                    months.forEach { (month, ts) ->
                        // In file order a month can come round again: its first transaction tells them apart.
                        stickyHeader(key = "m:" + ts.first().index) { MonthHeading(month) { picking = ts.first().date } }
                        items(ts, key = { "t:" + it.index }) { t -> TransactionRow(t, styles) { onOpenTransaction(t.index) } }
                    }
                }
                if (ui.next != null) {
                    item(key = "more") {
                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) {
                            FilledTonalButton(onClick = onLoadMore, enabled = !ui.loading) {
                                if (ui.loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                else Text("Load ${ui.pageSize} more")
                            }
                        }
                    }
                }
            }
        }
    }
    picking?.let { from ->
        val state = rememberDatePickerState(initialSelectedDateMillis = from.utcMillis())
        DatePickerDialog(
            onDismissRequest = { picking = null },
            confirmButton = {
                TextButton(onClick = {
                    val day: Long? = state.selectedDateMillis
                    if (day != null) onJump(day.utcDate())
                    picking = null
                }) { Text("Go") }
            },
            dismissButton = { TextButton(onClick = { picking = null }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }
}

private val MONTH_HEADING_HEIGHT = 40.dp
private val MONTH_YEAR = DateTimeFormatter.ofPattern("MMMM yyyy")

/** A month's heading in the list: tap it to pick a day and go there. */
@Composable
private fun MonthHeading(month: YearMonth, onClick: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier.fillMaxWidth().height(MONTH_HEADING_HEIGHT).clickable(onClickLabel = "Go to a date", onClick = onClick).padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(month.format(MONTH_YEAR), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Icon(Icons.Default.DateRange, contentDescription = null, tint = LocalLedgerColors.current.mutedInk, modifier = Modifier.size(18.dp))
        }
    }
}
