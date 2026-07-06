package ru.alexeystarchikov.moneywallet.reports.models

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.UIText
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType

@Immutable
data class ReportPresenter(
    val reportType: ReportClassType,
    val name: UIText,
    val description: UIText,
    val configName: String? = null
)

val EmptyReportPresenter =
    ReportPresenter(ReportClassType.None, UIText.Text(""), UIText.Text(""))
