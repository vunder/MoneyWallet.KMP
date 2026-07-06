package ru.alexeystarchikov.moneywallet.reports.domain

import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration

interface ReportQueryConditionBuilderFactory {
    fun create(configuration: ReportConfiguration): ReportQueryConditionBuilder
}