package ru.alexeystarchikov.moneywallet.projection.domain

import ru.alexeystarchikov.moneywallet.models.BudgetType

data class ProjectionBudgetContribution(
    val name: String,
    val type: BudgetType,
    val amount: String,
    val limitAmount: String?
)
