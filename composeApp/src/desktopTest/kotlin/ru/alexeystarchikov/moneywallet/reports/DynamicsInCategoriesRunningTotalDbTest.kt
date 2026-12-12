package ru.alexeystarchikov.moneywallet.reports

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.room3.Room
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.io.Buffer
import kotlinx.io.writeString
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dataImport.CsvDataImporter
import ru.alexeystarchikov.moneywallet.dataImport.DataField
import ru.alexeystarchikov.moneywallet.dataImport.FieldPositionInfo
import ru.alexeystarchikov.moneywallet.reports.application.DynamicsInCategoriesReportCalculator
import ru.alexeystarchikov.moneywallet.reports.application.ReportQueryConditionBuilderFactoryImpl
import ru.alexeystarchikov.moneywallet.reports.models.DynamicsInCategoryChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DynamicsInCategoriesRunningTotalDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )
    private val configuration = ReportConfigurationImpl(mutablePreferencesOf(), mock()).apply {
        setDateRange(ReportDateRange.Custom, ReportDateRange.Months1)
        setReportFrequency(ReportFrequency.Month)
    }
    private val sut = DynamicsInCategoriesReportCalculator(
        configuration,
        ReportQueryConditionBuilderFactoryImpl(),
        database,
        mock { every { preserveDecimalsFlow } returns flowOf(true) },
        mock {
            every { formatNumber(any(), any()) } returns ""
            every { getShortMonthNames() } returns List(12) { "m$it" }
            every { shortDateFormat } returns "dd.MM.yyyy"
        }
    )

    @AfterTest
    fun close() = database.close()

    private suspend fun import(vararg lines: String) {
        val account = database.accountDao.all().first().name
        val fields = listOf(DataField.Date, DataField.Account, DataField.Amount, DataField.Receiver, DataField.Category)
            .mapIndexed { i, f -> FieldPositionInfo(i, f, "") }
        val csv = Buffer().apply { lines.forEach { writeString(it.replace("ACC", account) + "\n") } }
        database.runInTransaction {
            CsvDataImporter("dd.MM.yyyy").importTransactions(csv, false, ',', database, emptyList(), fields, Job()) {}
        }
    }

    private suspend fun categoryId(name: String) = database.categoryDao.all().first { it.name == name }.id

    private fun range(fromMonth: Int, toMonth: Int) = configuration.setDates(
        arrayOf(LocalDateTime(2026, fromMonth, 1, 0, 0), LocalDateTime(2026, toMonth, 1, 0, 0))
    )

    private suspend fun item(name: String): DynamicsInCategoryChartItem {
        configuration.categories = listOf(categoryId(name))
        return sut.calculate {}.items.single() as DynamicsInCategoryChartItem
    }

    private fun DynamicsInCategoryChartItem.totals() = runningTotal.data.map { it.Date.month.ordinal + 1 to it.Value.intValue(false) }

    @Test
    fun runningTotalAccumulatesFromReportStartOnly() = runTest {
        import(
            "15.12.2025 10:00:00,ACC,-10,Shop,Food",
            "10.01.2026 10:00:00,ACC,-30,Shop,Food",
            "10.03.2026 10:00:00,ACC,-20,Shop,Food"
        )
        range(1, 4)
        assertEquals(listOf(1 to -30, 2 to -30, 3 to -50), item("Food").totals())
    }

    @Test
    fun barsKeepPerPeriodAmounts() = runTest {
        import(
            "10.01.2026 10:00:00,ACC,-30,Shop,Food",
            "10.03.2026 10:00:00,ACC,-20,Shop,Food"
        )
        range(1, 4)
        assertEquals(listOf(-30, 0, -20), item("Food").months.map { it.Value.intValue(false) })
    }

    @Test
    fun lineStartsAtFirstNonZeroPeriod() = runTest {
        import("10.02.2026 10:00:00,ACC,-5,Shop,Fun")
        range(1, 4)
        assertEquals(listOf(2 to -5, 3 to -5), item("Fun").totals())
    }

    @Test
    fun middleOfThreeEqualPointsIsDropped() = runTest {
        import(
            "10.01.2026 10:00:00,ACC,-30,Shop,Food",
            "10.04.2026 10:00:00,ACC,-1,Shop,Food"
        )
        range(1, 5)
        assertEquals(listOf(1 to -30, 3 to -30, 4 to -31), item("Food").totals())
    }

    @Test
    fun splitLinesCountTowardsTheirCategory() = runTest {
        import(
            "10.01.2026 10:00:00,ACC,-30,Shop,Food",
            ",,-10,,Food",
            ",,-20,,Fun",
            "10.02.2026 10:00:00,ACC,-4,Shop,Fun"
        )
        range(1, 3)
        assertEquals(listOf(1 to -20, 2 to -24), item("Fun").totals())
    }
}
