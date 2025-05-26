package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.SavedStateHandle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.convertToString
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class SplitEditViewModelUnitTest {
    private lateinit var savedStateHandle: SavedStateHandle
    private lateinit var categoryDaoMock: CategoryDao
    private lateinit var currencyDaoMock: CurrencyDao
    private val autoCorrectAmount = MutableStateFlow(false)
    private lateinit var transactionPreferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var sut: SplitEditViewModel

    @BeforeTest
    fun setup() {
        savedStateHandle = SavedStateHandle()

        categoryDaoMock = mock {
            every { getFlow(any()) } returns flowOf()
        }
        currencyDaoMock = mock(MockMode.autofill)
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { categoryDao } returns categoryDaoMock
            every { currencyDao } returns currencyDaoMock
        }

        transactionPreferenceAccessorMock = mock<TransactionPreferenceAccessor> {
            every { autoCorrectAmountFlow } returns autoCorrectAmount
        }

        sut = SplitEditViewModel(
            savedStateHandle,
            databaseMock,
            transactionPreferenceAccessorMock
        )
    }

    @Test
    fun `checkAmount should not change amount when autoCorrect is true and categoryId is null`() =
        runTest {
            listOf(10.0, -10.0).forEach { value ->
                autoCorrectAmount.emit(true)

                savedStateHandle["a"] = BigDecimal.fromDouble(value).convertToString()

                sut.checkAmount {}.join()

                assertEquals(BigDecimal.fromDouble(value), sut.amount.first())
            }
        }

    @Test
    fun `checkAmount should not change amount when autoCorrect is false and categoryId is null`() =
        runTest {
            autoCorrectAmount.emit(false)
            listOf(10.0, -10.0).forEach { value ->
                savedStateHandle["a"] = BigDecimal.fromDouble(value).convertToString()

                sut.checkAmount {}.join()

                assertEquals(BigDecimal.fromDouble(value), sut.amount.first())
            }
        }

    @Test
    fun `checkAmount should change amount to negative when autoCorrect is true and category expense`() =
        runTest {
            listOf(10.0, -10.0).forEach { value ->
                autoCorrectAmount.emit(true)
                every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = false))

                savedStateHandle["a"] = BigDecimal.fromDouble(value).convertToString()
                savedStateHandle["cid"] = Uuid.new().asString()

                sut.checkAmount {}.join()

                assertEquals(BigDecimal.fromDouble(value).abs().negate(), sut.amount.first())
            }
        }

    @Test
    fun `checkAmount should change amount to positive when autoCorrect is true and category income`() =
        runTest {
            listOf(10.0, -10.0).forEach { value ->
                autoCorrectAmount.emit(true)
                every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = true))

                savedStateHandle["a"] = BigDecimal.fromDouble(value).convertToString()
                savedStateHandle["cid"] = Uuid.new().asString()

                sut.checkAmount {}.join()

                assertEquals(BigDecimal.fromDouble(value).abs(), sut.amount.first())
            }
        }

    @Test
    fun `setCategoryId should save category`() {
        val id = Uuid.new()

        sut.setCategoryId(id)

        assertEquals(id.asString(), savedStateHandle["cid"])
    }

    @Test
    fun `setCategoryId should change amount from positive to negative`() = runTest {
        autoCorrectAmount.emit(true)
        withContext(Dispatchers.Default) {
            delay(100)
        }
        sut.setAmount(BigDecimal.fromDouble(14.5))
        sut.setCategoryId(null, false)

        assertEquals(BigDecimal.fromDouble(-14.5), sut.amount.first())
    }

    @Test
    fun `setCategoryId should not change amount from positive to negative when autoCorrect disabled`() =
        runTest {
            autoCorrectAmount.emit(false)
            sut.setAmount(BigDecimal.fromDouble(14.5))
            sut.setCategoryId(null, false)

            assertEquals(BigDecimal.fromDouble(14.5), sut.amount.first())
        }

    @Test
    fun `setCategoryId should change amount from negative to positive`() = runTest {
        autoCorrectAmount.emit(true)
        withContext(Dispatchers.Default) {
            delay(100)
        }
        sut.setAmount(BigDecimal.fromDouble(-14.5))
        sut.setCategoryId(null, true)

        assertEquals(BigDecimal.fromDouble(14.5), sut.amount.first())
    }

    @Test
    fun `setCategoryId should not change amount from negative to positive when autoCorrect disabled`() =
        runTest {
            autoCorrectAmount.emit(false)
            withContext(Dispatchers.Default) {
                delay(100)
            }
            sut.setAmount(BigDecimal.fromDouble(-14.5))
            sut.setCategoryId(null, true)

            assertEquals(BigDecimal.fromDouble(-14.5), sut.amount.first())
        }

    @Test
    fun `setCurrencyId should save currency`() = runTest {
        val id = Uuid.new()

        sut.setCurrencyId(id).join()

        assertEquals(id.asString(), savedStateHandle["curId"])
    }

    @Test
    fun `setCurrencyId should save main currency when currency is null`() = runTest {
        val id = Uuid.new()
        everySuspend { currencyDaoMock.main() } returns Currency(id = id)

        sut.setCurrencyId(null).join()

        assertEquals(id.asString(), savedStateHandle["curId"])
    }

    @Test
    fun `setProjectId should save project`() {
        val id = Uuid.new()

        sut.setProjectId(id)

        assertEquals(id, sut.getProjectId())
    }

    @Test
    fun `should be negative when amount is zero and category is null`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(null)
        sut.setCategoryId(Uuid.random())// explicitly setting value to trigger flow
        sut.setAmount(BigDecimal.ZERO)

        withContext(Dispatchers.Default) {
            delay(100)
        }

        assertTrue(sut.isNegative)
    }

    @Test
    fun `should be negative when amount is negative and category is null`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(null)
        sut.setCategoryId(Uuid.random())// explicitly setting value to trigger flow
        sut.setAmount(BigDecimal.ONE.negate())

        withContext(Dispatchers.Default) {
            delay(100)
        }

        assertTrue(sut.isNegative)
    }

    @Test
    fun `should be positive when amount is positive and category is null`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(null)
        sut.setCategoryId(Uuid.random())// explicitly setting value to trigger flow
        sut.setAmount(BigDecimal.ONE)

        withContext(Dispatchers.Default) {
            delay(100)
        }

        assertFalse(sut.isNegative)
    }

    @Test
    fun `should be negative when amount is zero and category is expense`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = false))
        sut.setCategoryId(Uuid.random())
        sut.setAmount(BigDecimal.ZERO)

        withContext(Dispatchers.Default) {
            delay(100)
        }

        assertTrue(sut.isNegative)
    }

    @Test
    fun `should be positive when amount is zero and category is income`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = true))
        sut.setCategoryId(Uuid.random())
        sut.setAmount(BigDecimal.ZERO)

        withContext(Dispatchers.Default) {
            delay(100)
        }

        assertFalse(sut.isNegative)
    }
}