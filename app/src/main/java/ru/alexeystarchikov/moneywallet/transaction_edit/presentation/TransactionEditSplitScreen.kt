package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1

@Composable
fun TransactionEditSplitScreen(
    modifier: Modifier = Modifier,
    viewModel: TransactionEditViewModel1,
) {
    val amount = viewModel.amountText.collectAsState()

    TransactionEditSplitContent(
        modifier = modifier,
        transactionAmount = amount,
        splits = persistentListOf()
    )
}