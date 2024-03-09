package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutEditViewModel
import java.math.BigDecimal
import java.util.UUID

@Composable
fun ShortcutEditPreferencesScreen(
    viewModel: ShortcutEditViewModel,
    onAmountChangeRequest: (BigDecimal, UUID) -> Unit,
    onCategoryChangeRequest: () -> Unit,
    onReceiverChangeRequest: () -> Unit,
    onAccountSelectRequest: () -> Unit,
    onProjectSelectRequest: () -> Unit
) {
    val shortText = remember { mutableStateOf(viewModel.shortText) }
    val longText = remember { mutableStateOf(viewModel.longText) }
    val account by viewModel.account.collectAsState(initial = null)
    val amountText by viewModel.amountText.collectAsState(initial = "?")
    val categoryText by viewModel.categoryText.collectAsState(initial = null)
    val receiverText by viewModel.receiverText.collectAsState(initial = null)
    val projectText by viewModel.projectText.collectAsState(initial = null)
    val confirmation = remember { mutableStateOf(viewModel.isConfirmed) }
    val memoText = remember { mutableStateOf(viewModel.memoText) }
    val contactText = remember { mutableStateOf(viewModel.contactText) }
    val tags = remember { mutableListOf(*viewModel.tags) }
    val allTags = viewModel.allTags.collectAsState()

    ShortcutEditPreferencesContent(
        shortTitleText = shortText,
        longTitleText = longText,
        amountText = amountText,
        onAmountChangeRequest = {
            onAmountChangeRequest(
                viewModel.getAmount(),
                account?.currency?.id ?: emptyGuid()
            )
        },
        categoryText = categoryText,
        onCategoryChangeRequest = { onCategoryChangeRequest() },
        onCategoryClear = { viewModel.setCategoryId(null) },
        receiverText = receiverText,
        onReceiverChangeRequest = { onReceiverChangeRequest() },
        onReceiverClear = { viewModel.setReceiverId(null) },
        accountNameText = account?.account?.name ?: "",
        accountBalanceText = account?.currency?.amountToText(
            account?.account?.balance ?: BigDecimal.ZERO
        ) ?: "",
        onAccountChangeRequest = onAccountSelectRequest,
        confirmedValue = confirmation,
        memoText = memoText,
        projectText = projectText,
        onProjectChangeRequest = { onProjectSelectRequest() },
        onProjectClear = { viewModel.setProjectId(null) },
        contactText = contactText,
        tags = tags,
        allTags = allTags
    )
}
