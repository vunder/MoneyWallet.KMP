package ru.alexeystarchikov.moneywallet.Reports.models

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType

@Immutable
data class ReportPresenter(
    val reportType: Class<out CustomReportViewModel>,
    val name: String,
    val description: String? = null,
    val configName: String? = null
)

val EmptyReportPresenter = ReportPresenter(CustomReportViewModel::class.java, "")
