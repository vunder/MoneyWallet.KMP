package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
    val haptics = LocalHapticFeedback.current
    DropdownMenu(
        expanded = splitBottomSheet != null,
        onDismissRequest = { splitBottomSheet = null }
    ) {
        DropdownMenuItem(text = { Text("edit") }, onClick = { /*TODO*/ })
        DropdownMenuItem(text = { Text("delete") }, onClick = { /*TODO*/ })
        DropdownMenuItem(text = { Text("duplicate") }, onClick = { /*TODO*/ })
    }

    TransactionEditSplitContent(
        modifier = modifier,
        transactionAmount = amount,
        sumAmount = splitsSum,
        splits = splits,
        onSplitClick = onSplitClick,
        onSplitLongClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            splitBottomSheet = it
        }
    )
}