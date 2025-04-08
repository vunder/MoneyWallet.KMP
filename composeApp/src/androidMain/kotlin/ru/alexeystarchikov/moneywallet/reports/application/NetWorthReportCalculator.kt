package ru.alexeystarchikov.moneywallet.reports.application

import androidx.room.RoomRawQuery
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.getCurrencyRateStatementForCurrency
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.toDate
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculationResult
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.uuid.Uuid

class NetWorthReportCalculator(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor
) : ReportCalculatorBase(configuration, database, preferenceAccessor), ReportCalculator {
    override val defaultDateRange: ReportDateRange = ReportDateRange.Year

    override suspend fun calculate(progress: (Int) -> Unit): ReportCalculationResult {
        if (database.transactionDao.noTransactions())
            return ReportCalculationResult()

        val currency = getCurrency()
        //Date range
        val dates = getDateRange()
        val transactionsConditions = StringBuilder()
        applyAccountsFilter(transactionsConditions)
        applyReceiversFilter(transactionsConditions)
        val hasCategories = applyCategoriesFilter(transactionsConditions, "Transaction")
        val hasProjects = applyProjectsFilter(transactionsConditions, "Transaction")
        applyConfirmationFilter(transactionsConditions)
        applyTagsFilter(transactionsConditions)
        val splitsConditions = StringBuilder()
        if (hasCategories || hasProjects) {
            transactionsConditions.append("AND ((SELECT COUNT(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)")
                .append("\n")
        }
        val currencyStatement =
            if (currency.isMain)
                currencyRateStatement
            else
                "($currencyRateStatement) / (${getCurrencyRateStatementForCurrency(currency.id.asString())})"
        //Getting initial value
        var sum = database.transactionDao.sumTransactions(
            RoomRawQuery(
                "SELECT TOTAL(`Transaction`.Amount * (${currencyStatement})) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date<?) $transactionsConditions"
            ) {
                it.bindText(1, DateTypeConverter.toString(dates[0]))
            }
        )
        if (hasCategories || hasProjects) {
            applyAccountsFilter(splitsConditions)
            applyReceiversFilter(splitsConditions)
            applyCategoriesFilter(splitsConditions, "Split")
            applyProjectsFilter(splitsConditions, "Split")
            applyConfirmationFilter(splitsConditions)
            sum = sum.add(
                database.transactionDao.sumTransactions(
                    RoomRawQuery(
                        "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date<?) $splitsConditions"
                    ) {
                        it.bindText(1, DateTypeConverter.toString(dates[0]))
                    }
                )
            )
        }
        val items = ArrayList<ChartItem>()
        val total = dates[0].date.daysUntil(dates[1].date).toFloat()
        val sdf = when (getFrequency()) {
            ReportFrequency.Day, ReportFrequency.Week -> SimpleDateFormat(
                "d MMMM",
                Locale.getDefault()
            )

            ReportFrequency.Month -> SimpleDateFormat("MMM yy", Locale.getDefault())
            ReportFrequency.Year, ReportFrequency.CustomYear ->
                SimpleDateFormat("yyyy", Locale.getDefault())
        }
        while (dates[0] < dates[1]) {
            val calendar = increaseDate(dates[0].date, getFrequency()).atTime(0, 0)
            //Transactions
            sum = sum.add(
                database.transactionDao.sumTransactions(
                    RoomRawQuery(
                        "SELECT TOTAL(`Transaction`.Amount * ($currencyStatement)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date>=?) AND (Date<?) $transactionsConditions"
                    ) {
                        it.bindText(1, DateTypeConverter.toString(dates[0]))
                        it.bindText(2, DateTypeConverter.toString(calendar))
                    }
                )
            )
            //Splits
            if (hasCategories || hasProjects) {
                sum += database.transactionDao.sumTransactions(
                    RoomRawQuery(
                        "SELECT TOTAL(Split.Amount * ($currencyStatement)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE (Date>=?) AND (Date<?) $splitsConditions"
                    ) {
                        it.bindText(1, DateTypeConverter.toString(dates[0]))
                        it.bindText(2, DateTypeConverter.toString(calendar))
                    }
                )
            }
            //Creating chart item
            if (sum.compareTo(BigDecimal.ZERO) != 0) {
                val item = ChartItem(
                    Id = Uuid.new(),
                    Date = dates[0],
                    Value = sum,
                    Title = sdf.format(dates[0].toDate()),
                    ValueText = currency.amountToText(sum),
                )
                items.add(item)
                val index = items.size - 3
                if (index > 0 && items[index].Value.compareTo(items[index + 1].Value) == 0 && items[index + 1].Value.compareTo(
                        items[index + 2].Value
                    ) == 0
                ) {
                    items.removeAt(index)
                }
            }
            progress(100 - (calendar.date.daysUntil(dates[1].date) / total * 100).toInt())
            dates[0] = calendar
        }
        return ReportCalculationResult(items)
    }
}