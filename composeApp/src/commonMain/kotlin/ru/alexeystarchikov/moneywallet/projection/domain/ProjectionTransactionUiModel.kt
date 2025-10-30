package ru.alexeystarchikov.moneywallet.projection.domain

import ru.alexeystarchikov.moneywallet.reports.models.UIText

data class ProjectionTransactionUiModel(
    val date: String,
    val year: String,
    val source: UIText,
    val dest: UIText,
    val receiver: String,
    val project: String,
    val memo: String,
    val amount: String,
    val account: String,
    val balance: String
)
