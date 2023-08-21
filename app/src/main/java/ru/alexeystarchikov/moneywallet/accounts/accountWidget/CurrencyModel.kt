package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import kotlinx.serialization.Serializable

@Serializable
data class CurrencyModel(
    val suffix: String,
    val isPrefix: Boolean,
    var digits: Int
)
