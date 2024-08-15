package ru.alexeystarchikov.moneywallet.Reports.domain

import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration

interface ReportCalculatorFactory {
    fun createCalculator(
        reportClassType: ReportClassType,
        configuration: ReportConfiguration
    ): ReportCalculator

    fun getAvailableViews(reportClassType: ReportClassType): AvailableViews
}