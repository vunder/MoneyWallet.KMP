package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource

@Composable
fun RowScope.FilteringToolbarButton(
    filterMode: TransactionFilterModeEnum,
    onChange:(TransactionFilterModeEnum)->Unit
) {
    var filterMenuOpened by remember { mutableStateOf(false) }
    IconButton(onClick = { filterMenuOpened = true }) {
        DrawableResource(
            drawableResId = when (filterMode) {
                TransactionFilterModeEnum.None -> R.drawable.ic_filter_none_black_24dp
                TransactionFilterModeEnum.NotConfirmedOnly -> R.drawable.ic_filter_not_confirmed_black_24dp
                TransactionFilterModeEnum.ConfirmedOnly -> R.drawable.ic_filter_confirmed_black_24dp
                TransactionFilterModeEnum.ExcludeTransfers -> R.drawable.ic_filter_no_transfers_black_24dp
                TransactionFilterModeEnum.TransfersOnly -> R.drawable.ic_filter_transfers_only_black_24dp
                TransactionFilterModeEnum.Incomes -> R.drawable.ic_arrow_income_24dp
                TransactionFilterModeEnum.Expenses -> R.drawable.ic_arrow_expense_24dp
            },
            contentDescription = stringResource(id = R.string.filter_none)
        )
    }
    DropdownMenu(
        expanded = filterMenuOpened,
        onDismissRequest = { filterMenuOpened = false }
    ) {
        DropdownMenuItem(
            leadingIcon = { DrawableResource(drawableResId = R.drawable.ic_filter_none_black_24dp) },
            text = {
                Text(
                    stringResource(id = R.string.filter_none),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = {
                onChange(TransactionFilterModeEnum.None)
                filterMenuOpened = false
            }
        )
        DropdownMenuItem(
            leadingIcon = { DrawableResource(drawableResId = R.drawable.ic_filter_not_confirmed_black_24dp) },
            text = {
                Text(
                    stringResource(id = R.string.filter_not_confirmed),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = {
                onChange(TransactionFilterModeEnum.NotConfirmedOnly)
                filterMenuOpened = false
            }
        )
        DropdownMenuItem(
            leadingIcon = { DrawableResource(drawableResId = R.drawable.ic_filter_confirmed_black_24dp) },
            text = {
                Text(
                    stringResource(id = R.string.filter_confirmed),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = {
                onChange(TransactionFilterModeEnum.ConfirmedOnly)
                filterMenuOpened = false
            }
        )
        DropdownMenuItem(
            leadingIcon = { DrawableResource(drawableResId = R.drawable.ic_filter_no_transfers_black_24dp) },
            text = {
                Text(
                    stringResource(id = R.string.filter_no_transfers),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = {
                onChange(TransactionFilterModeEnum.ExcludeTransfers)
                filterMenuOpened = false
            }
        )
        DropdownMenuItem(
            leadingIcon = { DrawableResource(drawableResId = R.drawable.ic_filter_transfers_only_black_24dp) },
            text = {
                Text(
                    stringResource(id = R.string.filter_transfers_only),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = {
                onChange(TransactionFilterModeEnum.TransfersOnly)
                filterMenuOpened = false
            }
        )
        DropdownMenuItem(
            leadingIcon = { DrawableResource(drawableResId = R.drawable.ic_arrow_income_24dp) },
            text = {
                Text(
                    stringResource(id = R.string.review_incomes),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = {
                onChange(TransactionFilterModeEnum.Incomes)
                filterMenuOpened = false
            }
        )
        DropdownMenuItem(
            leadingIcon = { DrawableResource(drawableResId = R.drawable.ic_arrow_expense_24dp) },
            text = {
                Text(
                    stringResource(id = R.string.review_expenses),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = {
                onChange(TransactionFilterModeEnum.Expenses)
                filterMenuOpened = false
            }
        )
    }
}
