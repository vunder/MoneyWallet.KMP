package ru.alexeystarchikov.moneywallet.Reports.application

import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor

class ReportCalculatorFactoryImpl(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor
) : ReportCalculatorFactory {
    override fun createCalculator(
        reportClassType: ReportClassType,
        configuration: ReportConfiguration
    ): ReportCalculator =
        when (reportClassType) {
            ReportClassType.NetWorth -> NetWorthReportCalculator(configuration, database, preferenceAccessor)
            else -> TODO("Not yet implemented")
        }
}