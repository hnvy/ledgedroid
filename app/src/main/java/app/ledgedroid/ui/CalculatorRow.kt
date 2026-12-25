package app.ledgedroid.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.ledgedroid.core.AmountKeys

/** The calculator row's height, for what has to stay clear of it. */
val CALCULATOR_ROW_HEIGHT: Dp = 48.dp

/**
 * The calculator row (Settings › Adding transactions): − + × ÷ ( ) and the decimal mark, just above the
 * keyboard while an amount is being typed. Many phones' number keyboards have no minus, × or ÷.
 */
@Composable
fun CalculatorRow(decimalMark: Char, onKey: (String) -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.fillMaxWidth().height(CALCULATOR_ROW_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
            AmountKeys.keys(decimalMark).forEach { key ->
                TextButton(onClick = { onKey(key) }, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f)) {
                    Text(key, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

/** [value] with the calculator row's [key] put in at its cursor. */
fun withKey(value: TextFieldValue, key: String): TextFieldValue {
    val edited = AmountKeys.insert(value.text, value.selection.start, value.selection.end, key)
    return TextFieldValue(edited.text, TextRange(edited.cursor))
}
