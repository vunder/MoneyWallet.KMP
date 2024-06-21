package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitUiModel

@Composable
fun TransactionEditSplitScreen(
    modifier: Modifier = Modifier,
    viewModel: TransactionEditViewModel1,
    onSplitClick: (SplitUiModel) -> Unit,
    onSplitDelete: (SplitUiModel) -> Unit,
    onSplitDuplicate: (SplitUiModel) -> Unit,
) {
    val amount = viewModel.amountText.collectAsState()
    val splits by viewModel.splits.collectAsState()
    val splitsSum = viewModel.splitsSum.collectAsState()

    var splitBottomSheet by remember { mutableStateOf<SplitUiModel?>(null) }
    val haptics = LocalHapticFeedback.current
    if (splitBottomSheet != null) {
        SplitBottomSheet(
            onDismiss = { splitBottomSheet = null },
            onEdit = { onSplitClick(splitBottomSheet!!) },
            onDelete = { onSplitDelete(splitBottomSheet!!) },
            onDuplicate = { onSplitDuplicate(splitBottomSheet!!) }
        )
    }

    TransactionEditSplitContent(
        modifier = modifier.padding(16.dp),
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