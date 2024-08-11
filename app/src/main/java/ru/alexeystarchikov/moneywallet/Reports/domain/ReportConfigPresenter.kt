package ru.alexeystarchikov.moneywallet.Reports.domain

data class ReportConfigPresenter(
    val type: ReportClassType,
    val configName: String? = null
)
