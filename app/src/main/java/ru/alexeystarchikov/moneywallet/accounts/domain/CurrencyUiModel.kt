package ru.alexeystarchikov.moneywallet.accounts.domain

import androidx.compose.runtime.Immutable
import java.util.UUID

@Immutable
data class CurrencyUiModel(
    val id: UUID,
    val name: String,
    val code: String,
    val suffix: String,
    val digits: Int
)
