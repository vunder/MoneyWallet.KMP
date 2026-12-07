package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_details_interest_rate
import moneywallet.composeapp.generated.resources.account_details_interest_tier_add
import moneywallet.composeapp.generated.resources.account_details_interest_tier_remove
import moneywallet.composeapp.generated.resources.baseline_clear_24
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Tiered rate editor: a single rate button by default; "Add tier" turns it into (lower bound, rate) rows.
 * @param tiers formatted (lower bound, rate) pairs, first lower bound is always 0
 */
@Composable
fun InterestTiersEditor(
    tiers: List<Pair<String, String>>,
    onRateClick: (Int) -> Unit,
    onFromClick: (Int) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.account_details_interest_rate),
            color = MaterialTheme.colorScheme.onSurface
        )
        if (tiers.size <= 1) {
            ElevatedButton(onClick = { onRateClick(0) }) {
                Text(
                    text = tiers.firstOrNull()?.second.orEmpty(),
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            tiers.forEachIndexed { index, (from, rate) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // First tier always starts at 0
                    ElevatedButton(onClick = { onFromClick(index) }, enabled = index > 0, modifier = Modifier.weight(1f)) {
                        Text(text = "≥ $from")
                    }
                    ElevatedButton(onClick = { onRateClick(index) }, modifier = Modifier.weight(1f)) {
                        Text(text = rate)
                    }
                    IconButton(onClick = { onRemove(index) }, enabled = index > 0) {
                        if (index > 0)
                            Icon(
                                painterResource(Res.drawable.baseline_clear_24),
                                stringResource(Res.string.account_details_interest_tier_remove)
                            )
                    }
                }
            }
        }
        TextButton(onClick = onAdd) {
            Text(stringResource(Res.string.account_details_interest_tier_add))
        }
    }
}
