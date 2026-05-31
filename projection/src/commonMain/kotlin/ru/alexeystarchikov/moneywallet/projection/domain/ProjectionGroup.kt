package ru.alexeystarchikov.moneywallet.projection.domain

data class ProjectionGroup(
    val monthTitle: String,
    val amount: String,
    val budgetAmount: String,
    val budgetContributions: List<ProjectionBudgetContribution>,
    val balance: String
)
