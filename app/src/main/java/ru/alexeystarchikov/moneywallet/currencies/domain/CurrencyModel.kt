package ru.alexeystarchikov.moneywallet.currencies.domain

import androidx.compose.runtime.Immutable
import java.util.UUID

@Immutable
data class CurrencyModel(
    val id: UUID,
    val name: String,
    val isoCode: String,
    val suffix: String,
    val isMain: Boolean,
    val rateText: String,
    val dateText: String
)
