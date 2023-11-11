package ru.alexeystarchikov.moneywallet.budgets.domain

import androidx.compose.runtime.Stable
import java.util.UUID

@Stable
data class BudgetUiModel(
    val id: UUID,
    val period: String,
    val name: String,
    val percent: Float,
    val percentText: String,
    val limitText: String,
    val balanceText: String
)
