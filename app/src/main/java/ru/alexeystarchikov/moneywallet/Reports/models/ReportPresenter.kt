package ru.alexeystarchikov.moneywallet.Reports.models

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType

@Immutable
data class ReportPresenter(
    val reportType: ReportClassType,
    val name: String,
    val description: String? = null,
    val configName: String? = null
)

val EmptyReportPresenter = ReportPresenter(ReportClassType.None, "")
