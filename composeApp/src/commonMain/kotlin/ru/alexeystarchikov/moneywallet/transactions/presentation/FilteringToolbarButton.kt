package ru.alexeystarchikov.moneywallet.transactions.presentation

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
import moneywallet.composeapp.generated.resources.Res
import moneywallet.transactions_kit.generated.resources.Res as TransactionsKitRes
import moneywallet.composeapp.generated.resources.filter_confirmed
import moneywallet.composeapp.generated.resources.filter_no_transfers
import moneywallet.composeapp.generated.resources.filter_none
import moneywallet.composeapp.generated.resources.filter_not_confirmed
import moneywallet.composeapp.generated.resources.filter_transfers_only
import moneywallet.transactions_kit.generated.resources.ic_arrow_expense_24dp
import moneywallet.transactions_kit.generated.resources.ic_arrow_income_24dp
import moneywallet.composeapp.generated.resources.ic_filter_confirmed_black_24dp
import moneywallet.composeapp.generated.resources.ic_filter_no_transfers_black_24dp
import moneywallet.composeapp.generated.resources.ic_filter_none_black_24dp
import moneywallet.composeapp.generated.resources.ic_filter_not_confirmed_black_24dp
import moneywallet.composeapp.generated.resources.ic_filter_transfers_only_black_24dp
import moneywallet.composeapp.generated.resources.review_expenses
import moneywallet.composeapp.generated.resources.review_incomes
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@Composable
fun FilteringToolbarButton(
    filterMode: TransactionFilterModeEnum,
    onChange:(TransactionFilterModeEnum)->Unit
) {
    var filterMenuOpened by remember { mutableStateOf(false) }
    IconButton(onClick = { filterMenuOpened = true }) {
        DrawableResource(
            drawableRes = when (filterMode) {
                TransactionFilterModeEnum.None -> Res.drawable.ic_filter_none_black_24dp
                TransactionFilterModeEnum.NotConfirmedOnly -> Res.drawable.ic_filter_not_confirmed_black_24dp
                TransactionFilterModeEnum.ConfirmedOnly -> Res.drawable.ic_filter_confirmed_black_24dp
                TransactionFilterModeEnum.ExcludeTransfers -> Res.drawable.ic_filter_no_transfers_black_24dp
                TransactionFilterModeEnum.TransfersOnly -> Res.drawable.ic_filter_transfers_only_black_24dp
                TransactionFilterModeEnum.Incomes -> TransactionsKitRes.drawable.ic_arrow_income_24dp
                TransactionFilterModeEnum.Expenses -> TransactionsKitRes.drawable.ic_arrow_expense_24dp
            },
            contentDescription = stringResource(Res.string.filter_none),
            tint = when (filterMode) {
                TransactionFilterModeEnum.Incomes -> customColors.amountPositiveColor
                TransactionFilterModeEnum.Expenses -> customColors.amountNegativeColor
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
    DropdownMenu(
        expanded = filterMenuOpened,
        onDismissRequest = { filterMenuOpened = false }
    ) {
        DropdownMenuItem(
            leadingIcon = {
                DrawableResource(
                    Res.drawable.ic_filter_none_black_24dp,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    stringResource(Res.string.filter_none),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = {
                onChange(TransactionFilterModeEnum.None)
                filterMenuOpened = false
            }
        )
        DropdownMenuItem(
            leadingIcon = {
                DrawableResource(
                    Res.drawable.ic_filter_not_confirmed_black_24dp,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    stringResource(Res.string.filter_not_confirmed),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = {
                onChange(TransactionFilterModeEnum.NotConfirmedOnly)
                filterMenuOpened = false
            }
        )
        DropdownMenuItem(
            leadingIcon = {
                DrawableResource(
                    drawableRes = Res.drawable.ic_filter_confirmed_black_24dp,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    stringResource(Res.string.filter_confirmed),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = {
                onChange(TransactionFilterModeEnum.ConfirmedOnly)
                filterMenuOpened = false
            }
        )
        DropdownMenuItem(
            leadingIcon = {
                DrawableResource(
                    drawableRes = Res.drawable.ic_filter_no_transfers_black_24dp,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    stringResource(Res.string.filter_no_transfers),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = {
                onChange(TransactionFilterModeEnum.ExcludeTransfers)
                filterMenuOpened = false
            }
        )
        DropdownMenuItem(
            leadingIcon = {
                DrawableResource(
                    drawableRes = Res.drawable.ic_filter_transfers_only_black_24dp,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    stringResource(Res.string.filter_transfers_only),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = {
                onChange(TransactionFilterModeEnum.TransfersOnly)
                filterMenuOpened = false
            }
        )
        DropdownMenuItem(
            leadingIcon = {
                DrawableResource(
                    drawableRes = TransactionsKitRes.drawable.ic_arrow_income_24dp,
                    tint = customColors.amountPositiveColor
                )
            },
            text = {
                Text(
                    stringResource(Res.string.review_incomes),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            onClick = {
                onChange(TransactionFilterModeEnum.Incomes)
                filterMenuOpened = false
            }
        )
        DropdownMenuItem(
            leadingIcon = {
                DrawableResource(
                    drawableRes = TransactionsKitRes.drawable.ic_arrow_expense_24dp,
                    tint = customColors.amountNegativeColor
                )
            },
            text = {
                Text(
                    stringResource(Res.string.review_expenses),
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
