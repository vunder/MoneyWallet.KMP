package ru.alexeystarchikov.moneywallet.reports.application

import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilder
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilderFactory

class ReportQueryConditionBuilderFactoryImpl : ReportQueryConditionBuilderFactory {
    override fun create(configuration: ReportConfiguration): ReportQueryConditionBuilder =
        ReportQueryConditionBuilderImpl(configuration)
}