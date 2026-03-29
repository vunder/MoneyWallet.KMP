package ru.alexeystarchikov.moneywallet.projection.domain

data class ProjectionSummaryModel(
    val total: String,
    val balance: String
) {
    companion object {
        val EMPTY = ProjectionSummaryModel("", "")
    }
}
