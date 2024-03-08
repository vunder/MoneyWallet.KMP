package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutEditViewModel
import java.math.BigDecimal
import java.util.UUID

@Composable
fun ShortcutEditPreferencesScreen(
    shortcutId: String?,
    amount: BigDecimal?,
    onAmountChangeRequest: (BigDecimal, UUID) -> Unit,
    onCategoryChangeRequest: () -> Unit,
    accountId: UUID?,
    onAccountSelectRequest: () -> Unit
) {
    val viewModel: ShortcutEditViewModel = hiltViewModel()
    amount?.let { viewModel.setAmount(it) }
    accountId?.let { viewModel.setAccountId(it) }

    val account by viewModel.account.collectAsState(initial = null)
    val amountText by viewModel.amountText.collectAsState(initial = "")
    val allTags = viewModel.allTags.collectAsState()
    val categoryText = remember { mutableStateOf("") }

    ShortcutEditPreferencesContent(
        shortTitleText = remember { mutableStateOf("") },
        longTitleText = remember { mutableStateOf("") },
        amountText = amountText,
        onAmountChangeRequest = {
            onAmountChangeRequest(
                viewModel.getAmount(),
                account?.currency?.id ?: emptyGuid()
            )
        },
        categoryText = categoryText.value,
        onCategoryChangeRequest = { onCategoryChangeRequest() },
        onCategoryClear = {},
        receiverText = remember { mutableStateOf("") },
        onReceiverChangeRequest = {},
        onReceiverClear = {},
        accountNameText = account?.account?.name ?: "",
        accountBalanceText = account?.currency?.amountToText(
            account?.account?.balance ?: BigDecimal.ZERO
        ) ?: "",
        onAccountChangeRequest = onAccountSelectRequest,
        confirmedValue = remember { mutableStateOf(false) },
        useLocationValue = remember { mutableStateOf(true) },
        memoText = remember { mutableStateOf("") },
        projectText = remember { mutableStateOf("") },
        onProjectChangeRequest = {},
        onProjectClear = {},
        contactText = remember { mutableStateOf("") },
        tags = remember { mutableListOf() },
        allTags = allTags
    )
}
