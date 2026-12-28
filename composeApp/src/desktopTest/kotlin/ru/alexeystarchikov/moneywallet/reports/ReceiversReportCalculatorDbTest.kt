package ru.alexeystarchikov.moneywallet.reports

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.paging.LoadState
import androidx.paging.PagingDataEvent
import androidx.paging.PagingDataPresenter
import androidx.room3.Room
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.writeString
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.dataImport.CsvDataImporter
import ru.alexeystarchikov.moneywallet.dataImport.DataField
import ru.alexeystarchikov.moneywallet.dataImport.FieldPositionInfo
import ru.alexeystarchikov.moneywallet.reports.application.ReceiversReportCalculator
import ru.alexeystarchikov.moneywallet.reports.application.ReportQueryConditionBuilderFactoryImpl
import ru.alexeystarchikov.moneywallet.reports.models.ISecondaryValue
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ReceiversReportCalculatorDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )
    private val configuration = ReportConfigurationImpl(mutablePreferencesOf(), mock()).apply {
        setDateRange(ReportDateRange.AllTheTime, ReportDateRange.Months1)
    }
    private val sut = ReceiversReportCalculator(
        configuration,
        ReportQueryConditionBuilderFactoryImpl(),
        database,
        mock { every { preserveDecimalsFlow } returns flowOf(true) },
        mock { every { formatNumber(any(), any()) } returns "" }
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

    private suspend fun shopTotal() = sut.calculate {}.items.single { it.Title == "Shop" }.Value

    private suspend fun seed() = import(
        "01.02.2026 10:00:00,ACC,-30,Shop,Food",
        ",,-10,,Food",
        ",,-20,,Fun",
        "02.02.2026 10:00:00,ACC,-5,Shop,Food"
    )

    @Test
    fun categoryFoundOnlyInsideSplitCountsSplitAmount() = runTest {
        seed()
        configuration.categories = listOf(categoryId("Fun"))
        assertEquals(0, shopTotal().compareTo(BigDecimal.fromInt(-20)))
    }

    @Test
    fun categoryFilterSumsMatchingSplitLinesAndPlainTransactions() = runTest {
        seed()
        configuration.categories = listOf(categoryId("Food"))
        assertEquals(0, shopTotal().compareTo(BigDecimal.fromInt(-15)))
    }

    @Test
    fun noFilterCountsWholeAmounts() = runTest {
        seed()
        assertEquals(0, shopTotal().compareTo(BigDecimal.fromInt(-35)))
    }

    private suspend fun seedTree() = import(
        "01.02.2026 10:00:00,ACC,-1,Friends,Food",
        "01.02.2026 10:00:00,ACC,-10,Friends:Ann,Food",
        "01.02.2026 10:00:00,ACC,-40,Friends:Bob,Food",
        "01.02.2026 10:00:00,ACC,-2,Friends:Ann:Kid,Food",
        "01.02.2026 10:00:00,ACC,-45,Shop,Food",
        "01.02.2026 10:00:00,ACC,-60,Work:Boss,Food"
    )

    private suspend fun receiverId(fullName: String) =
        database.receiverDao.all().first { it.fullName == fullName }.id

    /** Title, own value and value with descendants of every row */
    private suspend fun rows() = sut.calculate {}.items.map {
        Triple(
            it.Title,
            it.Value.intValue(false),
            (it as ISecondaryValue).secondaryValue.intValue(false)
        )
    }

    private suspend fun TestScope.transactionCount(title: String): Int {
        val item = sut.calculate {}.items.single { it.Title.trim() == title }
        val presenter = object : PagingDataPresenter<TransactionDetails>(coroutineContext) {
            override suspend fun presentPagingDataEvent(event: PagingDataEvent<TransactionDetails>) = Unit
        }
        val data = sut.getChartItemTransactions(item).first()
        val loading = launch { presenter.collectFrom(data) }
        presenter.loadStateFlow.first { it?.refresh is LoadState.NotLoading }
        loading.cancel()
        return presenter.size
    }

    @Test
    fun parentsOnlyIsDefaultAndShowsOneTotalPerRoot() = runTest {
        seedTree()
        assertEquals(
            listOf(Triple("Work", -60, -60), Triple("Friends", -53, -53), Triple("Shop", -45, -45)),
            rows()
        )
    }

    @Test
    fun hierarchyShowsOwnAndTotalSortedByTotalWithinParent() = runTest {
        seedTree()
        configuration.setSplitReceivers(true)
        assertEquals(
            listOf(
                Triple("Work", 0, -60),
                Triple("     Boss", -60, -60),
                Triple("Friends", -1, -53),
                Triple("     Bob", -40, -40),
                Triple("     Ann", -10, -12),
                Triple("          Kid", -2, -2),
                Triple("Shop", -45, -45)
            ),
            rows()
        )
    }

    @Test
    fun receiverSelectedWithoutParentGetsOwnRow() = runTest {
        seedTree()
        configuration.receivers = listOf(receiverId("Friends"), receiverId("Friends:Ann:Kid"))
        val expected = listOf(Triple("Friends:Ann:Kid", -2, -2), Triple("Friends", -1, -1))
        assertEquals(expected, rows())
        configuration.setSplitReceivers(true)
        assertEquals(expected, rows())
    }

    @Test
    fun parentsOnlyOpensTransactionsOfSelectedDescendants() = runTest {
        seedTree()
        assertEquals(4, transactionCount("Friends"))
        configuration.receivers =
            listOf(receiverId("Friends"), receiverId("Friends:Ann"), receiverId("Friends:Ann:Kid"))
        assertEquals(3, transactionCount("Friends"))
    }

    @Test
    fun hierarchyOpensOwnTransactionsOnly() = runTest {
        seedTree()
        configuration.setSplitReceivers(true)
        assertEquals(1, transactionCount("Friends"))
    }
}
