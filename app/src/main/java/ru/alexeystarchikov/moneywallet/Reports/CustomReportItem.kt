package ru.alexeystarchikov.moneywallet.Reports

import com.brandongogetap.stickyheaders.exposed.StickyHeader
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter

internal open class CustomReportItem(
    var isHeader: Boolean = false
)

internal class ReportGroup(
    val isCustom: Boolean
) : CustomReportItem(true), StickyHeader

internal class ReportItem(
    val presenter: ReportPresenter
) : CustomReportItem()
