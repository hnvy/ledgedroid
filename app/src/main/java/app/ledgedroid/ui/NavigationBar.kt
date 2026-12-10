package app.ledgedroid.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

/** The bottom navigation bar (Settings › Reports & display): Accounts · Transactions · Payees · Reports. */
@Composable
fun LedgerNavigationBar(selected: LedgerViewModel.Tab, onSelect: (LedgerViewModel.Tab) -> Unit) {
    NavigationBar {
        LedgerViewModel.Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { if (tab != selected) onSelect(tab) },
                icon = { Icon(iconOf(tab), contentDescription = null) },
                label = { Text(tab.label) },
            )
        }
    }
}

private fun iconOf(tab: LedgerViewModel.Tab): ImageVector = when (tab) {
    LedgerViewModel.Tab.ACCOUNTS -> Icons.Default.Home
    LedgerViewModel.Tab.TRANSACTIONS -> Icons.Default.DateRange
    LedgerViewModel.Tab.PAYEES -> Icons.Default.Person
    LedgerViewModel.Tab.REPORTS -> Icons.Default.Star
}
