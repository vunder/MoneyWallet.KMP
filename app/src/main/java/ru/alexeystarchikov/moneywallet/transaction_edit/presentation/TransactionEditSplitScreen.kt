package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitUiModel

@Composable
fun TransactionEditSplitScreen(
    modifier: Modifier = Modifier,
    viewModel: TransactionEditViewModel1,
    onSplitClick: (SplitUiModel) -> Unit,
) {
    val amount = viewModel.amountText.collectAsState()
    val splits by viewModel.splits.collectAsState()
    val splitsSum = viewModel.splitsSum.collectAsState()

    var splitBottomSheet by remember { mutableStateOf<SplitUiModel?>(null) }

    TransactionEditSplitContent(
        modifier = modifier,
        transactionAmount = amount,
        sumAmount = splitsSum,
        splits = splits,
        onSplitClick = onSplitClick,
        onSplitLongClick = { splitBottomSheet = it }
    )
}