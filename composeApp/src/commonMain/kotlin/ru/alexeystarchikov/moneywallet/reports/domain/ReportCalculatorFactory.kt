package ru.alexeystarchikov.moneywallet.reports.domain

import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration

interface ReportCalculatorFactory {
    fun createCalculator(
        reportClassType: ReportClassType,
        configuration: ReportConfiguration
    ): ReportCalculator

    fun getAvailableViews(reportClassType: ReportClassType): AvailableViews
}