package ru.alexeystarchikov.moneywallet.reports.domain

data class AvailableViews(
    val lineView: Boolean,
    val barView: Boolean,
    val pieView: Boolean,
    val listView: Boolean,
    val transactionsView: Boolean,
    val barFirst: Boolean = false
)
