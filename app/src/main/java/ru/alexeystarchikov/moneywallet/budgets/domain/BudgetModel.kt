package ru.alexeystarchikov.moneywallet.budgets.domain

import androidx.compose.runtime.Stable
import java.util.UUID

@Stable
data class BudgetModel(
    val id: UUID,
    val name: String
)
