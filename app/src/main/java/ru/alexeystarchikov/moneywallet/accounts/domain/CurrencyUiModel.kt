package ru.alexeystarchikov.moneywallet.accounts.domain

import androidx.compose.runtime.Immutable
import com.benasher44.uuid.Uuid

@Immutable
data class CurrencyUiModel(
    val id: Uuid,
    val name: String,
    val code: String,
    val suffix: String,
    val digits: Int
)
