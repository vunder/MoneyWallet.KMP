package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.collections.immutable.toImmutableList

@Composable
fun ShortcutEditPreferencesScreen(shortcutId: String?) {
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
        accountNameText = remember { mutableStateOf("") },
        accountBalanceText = remember { mutableStateOf("") },
        onAccountChangeRequest = {},
        confirmedValue = remember { mutableStateOf(false) },
        useLocationValue = remember { mutableStateOf(true) },
        memoText = remember { mutableStateOf("") },
        projectText = remember { mutableStateOf("") },
        onProjectChangeRequest = {},
        onProjectClear = {},
        contactText = remember { mutableStateOf("") },
        tags = remember { mutableListOf() },
        allTags = emptyList<String>().toImmutableList()
    )
}
