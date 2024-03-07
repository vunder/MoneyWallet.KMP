package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutEditViewModel
import java.math.BigDecimal
import java.util.UUID

@Composable
fun ShortcutEditPreferencesScreen(
    shortcutId: String?,
    accountId: UUID?,
    onAccountSelectRequest: () -> Unit
) {
    val viewModel: ShortcutEditViewModel = hiltViewModel()
    accountId?.let { viewModel.setAccountId(it) }
    val account by viewModel.account.collectAsState(initial = null)
    val allTags = viewModel.allTags.collectAsState()
    val amountText = remember { mutableStateOf("") }
    val categoryText = remember { mutableStateOf("") }

    ShortcutEditPreferencesContent(
        shortTitleText = remember { mutableStateOf("") },
        longTitleText = remember { mutableStateOf("") },
        amountText = amountText,
        onAmountChangeRequest = { amountText.value = "$345.77" },
        categoryText = categoryText,
        onCategoryChangeRequest = {},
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
