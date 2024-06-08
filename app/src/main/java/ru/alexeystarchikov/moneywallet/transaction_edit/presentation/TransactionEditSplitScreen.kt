package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1

@Composable
fun TransactionEditSplitScreen(
    modifier: Modifier = Modifier,
    viewModel: TransactionEditViewModel1,
) {
    val amount = viewModel.amountText.collectAsState()
    val splits by viewModel.splits.collectAsState()
    val splitsSum = viewModel.splitsSum.collectAsState()

    TransactionEditSplitContent(
        modifier = modifier,
        transactionAmount = amount,
        sumAmount = splitsSum,
        splits = splits
    )
}