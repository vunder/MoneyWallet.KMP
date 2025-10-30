package ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain

import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel

data class ShortcutData(
    val id: String,
    val shortText: String,
    val longText: String?,
    val transaction: TransactionUiModel.DataUiModel,
    val tags: List<String> = emptyList()
)
