package ru.alexeystarchikov.moneywallet.viewModels

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.rules.TestRule
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.any
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import java.math.BigDecimal
import java.util.UUID

@ExperimentalCoroutinesApi
class AmountViewModelUnitTest {
    private lateinit var daoMock: CurrencyDao
    private lateinit var viewModel: AmountViewModel
    private lateinit var currency: Currency

    @get:Rule
    var rule: TestRule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() = runBlocking {
        Dispatchers.setMain(testDispatcher)

        currency = Currency(digits = 2)

        daoMock = Mockito.mock(CurrencyDao::class.java)
        Mockito.`when`(daoMock.get(any(UUID::class.java))).thenReturn(currency)

        val dbMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        Mockito.`when`(dbMock.currencyDao).thenReturn(daoMock)

        viewModel = AmountViewModel(MoneyWalletDatabase(dbMock), SavedStateHandle())
        viewModel.setup(BigDecimal.ZERO, UUID.randomUUID(), false, NegativeSignUsage.DontCare)
    }

    @Test
    fun shouldReturn524() {
        viewModel.inputNumber("5")
        viewModel.inputNumber("2")
        viewModel.inputNumber("4")
        Assertions.assertEquals(524.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun shouldReturn524Too() {
        viewModel.inputNumber("5")
        viewModel.inputNumber("2")
        viewModel.inputNumber("4")
        viewModel.separator()
        Assertions.assertEquals(524.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun shouldReturn524_1() {
        viewModel.inputNumber("5")
        viewModel.inputNumber("2")
        viewModel.inputNumber("4")
        viewModel.separator()
        viewModel.inputNumber("1")
        Assertions.assertEquals(524.1, viewModel.currentNumber.toDouble(), 0.01)
    }

    @Test
    fun shouldReturn123_456() {
        viewModel.inputNumber("1")
        viewModel.inputNumber("2")
        viewModel.inputNumber("3")
        viewModel.separator()
        viewModel.inputNumber("4")
        viewModel.inputNumber("5")
        viewModel.inputNumber("6")
        Assertions.assertEquals(123.456, viewModel.currentNumber.toDouble(), 1e-4)
    }

    @Test
    fun shouldReturn583839_5831() {
        viewModel.inputNumber("5")
        viewModel.inputNumber("8")
        viewModel.inputNumber("3")
        viewModel.inputNumber("8")
        viewModel.inputNumber("3")
        viewModel.inputNumber("9")
        viewModel.separator()
        viewModel.inputNumber("5")
        viewModel.inputNumber("8")
        viewModel.inputNumber("3")
        viewModel.inputNumber("1")
        Assertions.assertEquals(583839.5831, viewModel.currentNumber.toDouble(), 1e-5)
    }

    @Test
    fun shouldReturn123_456_del_del_del() {
        viewModel.inputNumber("1")
        viewModel.inputNumber("2")
        viewModel.inputNumber("3")
        viewModel.separator()
        viewModel.inputNumber("4")
        viewModel.inputNumber("5")
        viewModel.inputNumber("6")
        viewModel.back()
        viewModel.back()
        viewModel.back()
        Assertions.assertEquals(123.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun shouldReturn123_456_del_del_del_1() {
        viewModel.inputNumber("1")
        viewModel.inputNumber("2")
        viewModel.inputNumber("3")
        viewModel.separator()
        viewModel.inputNumber("4")
        viewModel.inputNumber("5")
        viewModel.inputNumber("6")
        viewModel.back()
        viewModel.back()
        viewModel.back()
        viewModel.inputNumber("1")
        Assertions.assertEquals(123.1, viewModel.currentNumber.toDouble(), 1e-2)
    }

    @Test
    fun shouldReturn123_456_del_del_del_del() {
        viewModel.inputNumber("1")
        viewModel.inputNumber("2")
        viewModel.inputNumber("3")
        viewModel.separator()
        viewModel.inputNumber("4")
        viewModel.inputNumber("5")
        viewModel.inputNumber("6")
        viewModel.back()
        viewModel.back()
        viewModel.back()
        viewModel.back()
        Assertions.assertEquals(12.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun shouldReturn123_456_del_del_del_del_1() {
        viewModel.inputNumber("1")
        viewModel.inputNumber("2")
        viewModel.inputNumber("3")
        viewModel.separator()
        viewModel.inputNumber("4")
        viewModel.inputNumber("5")
        viewModel.inputNumber("6")
        viewModel.back()
        viewModel.back()
        viewModel.back()
        viewModel.back()
        viewModel.inputNumber("1")
        Assertions.assertEquals(121.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun number_after_operation() {
        viewModel.inputNumber("1")
        viewModel.inputNumber("0")
        viewModel.inputNumber("1")
        viewModel.plus()
        viewModel.inputNumber("4")
        viewModel.inputNumber("2")
        viewModel.separator()
        viewModel.inputNumber("1")
        Assertions.assertEquals("101 + ", viewModel.history)
        Assertions.assertEquals(42.1, viewModel.currentNumber.toDouble(), 1e-2)
    }

    @Test
    fun plus_operation() = runTest {
        viewModel.setup(BigDecimal.ZERO, UUID.randomUUID(), false, NegativeSignUsage.DontCare)
        viewModel.inputNumber("1")
        viewModel.inputNumber("0")
        viewModel.inputNumber("1")
        viewModel.plus()
        viewModel.inputNumber("4")
        viewModel.inputNumber("2")
        viewModel.separator()
        viewModel.inputNumber("1")
        viewModel.equals()
        Assertions.assertEquals(143.1, viewModel.currentNumber.toDouble(), 1e-2)
        Assertions.assertEquals("", viewModel.history)
    }

    @Test
    fun plus_minus_operations() = runTest {
        viewModel.setup(BigDecimal.ZERO, UUID.randomUUID(), false, NegativeSignUsage.DontCare)
        viewModel.inputNumber("1")
        viewModel.plus()
        viewModel.inputNumber("2")
        viewModel.plus()
        viewModel.inputNumber("3")
        viewModel.minus()
        viewModel.inputNumber("1")
        viewModel.inputNumber("0")
        viewModel.plus()
        viewModel.inputNumber("1")
        viewModel.inputNumber("5")
        viewModel.separator()
        viewModel.inputNumber("1")
        viewModel.equals()
        Assertions.assertEquals(11.1, viewModel.currentNumber.toDouble(), 1e-2)
    }

    @Test
    fun inputingNegative() = runTest {
        viewModel.setup(BigDecimal.TEN, UUID.randomUUID(), true, NegativeSignUsage.DontCare)
        viewModel.inputNumber("3")
        viewModel.multiply()
        viewModel.inputNumber("2")
        Assertions.assertEquals("-3 × ", viewModel.history)
        viewModel.equals()
        Assertions.assertEquals(-6.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun startsFromTen() = runTest {
        viewModel.setup(BigDecimal.TEN, UUID.randomUUID(), false, NegativeSignUsage.DontCare)
        viewModel.minus()
        viewModel.inputNumber("3")
        viewModel.multiply()
        viewModel.inputNumber("2")
        Assertions.assertEquals("10 - 3 × ", viewModel.history)
        viewModel.equals()
        Assertions.assertEquals(14.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun changingSign() = runTest {
        viewModel.setup(BigDecimal.TEN, UUID.randomUUID(), false, NegativeSignUsage.DontCare)
        viewModel.plus()
        viewModel.inputNumber("1")
        viewModel.inputNumber("0")
        viewModel.sign()
        viewModel.inputNumber("4")
        viewModel.equals()
        Assertions.assertEquals(-94.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun deviceByZeroInEquals() = runTest {
        viewModel.setup(BigDecimal.TEN, UUID.randomUUID(), false, NegativeSignUsage.DontCare)
        viewModel.divide()
        viewModel.inputNumber("0")
        viewModel.equals()
        Assertions.assertEquals(0.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun clearOperation() = runTest {
        viewModel.setup(BigDecimal.TEN, UUID.randomUUID(), false, NegativeSignUsage.DontCare)
        viewModel.plus()
        viewModel.inputNumber("1")
        viewModel.inputNumber("0")
        viewModel.sign()
        viewModel.inputNumber("4")
        viewModel.reset()
        Assertions.assertEquals(0.0, viewModel.currentNumber.toDouble(), 0.0)
        Assertions.assertEquals("", viewModel.history)
    }

    @Test
    fun longFraction() = runTest {
        viewModel.inputNumber("4")
        viewModel.inputNumber("7")
        viewModel.separator()
        viewModel.inputNumber("1")
        viewModel.inputNumber("2")
        viewModel.inputNumber("3")
        viewModel.inputNumber("4")
        viewModel.inputNumber("5")
        viewModel.plus()
        Assertions.assertEquals("47.12345 + ", viewModel.history)
        viewModel.inputNumber("1")
        viewModel.equals()
        Assertions.assertEquals(48.12345, viewModel.currentNumber.toDouble(), 1e-6)
    }

    @Test
    fun backAfterSetup() = runTest {
        viewModel.setup(
            BigDecimal.valueOf(144.55),
            UUID.randomUUID(),
            false,
            NegativeSignUsage.DontCare
        )
        viewModel.back()
        viewModel.back()
        viewModel.separator()
        viewModel.inputNumber("3")
        Assertions.assertEquals(144.3, viewModel.currentNumber.toDouble(), 1e-2)
    }

    @Test
    fun operationsAfterEquals() = runTest {
        viewModel.inputNumber("1")
        viewModel.inputNumber("0")
        viewModel.minus()
        viewModel.inputNumber("3")
        viewModel.equals()
        viewModel.plus()
        Assertions.assertEquals("7 + ", viewModel.history)
        viewModel.inputNumber("3")
        viewModel.equals()
        Assertions.assertEquals(10.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun crashOnMinusAfterReset() {
        viewModel.inputNumber("1")
        viewModel.inputNumber("0")
        viewModel.minus()
        viewModel.inputNumber("3")
        viewModel.plus()
        viewModel.reset()
        viewModel.inputNumber("2")
        viewModel.inputNumber("6")
        viewModel.separator()
        viewModel.inputNumber("0")
        viewModel.minus()
        Assertions.assertEquals("26.0 - ", viewModel.history)
        Assertions.assertEquals(26.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun crashOnClear() = runTest {
        viewModel.inputNumber("7")
        viewModel.inputNumber("6")
        viewModel.inputNumber("9")
        viewModel.minus()
        viewModel.sign()
        viewModel.inputNumber("6")
        viewModel.separator()
        viewModel.divide()
        viewModel.inputNumber("1")
        viewModel.inputNumber("9")
        viewModel.inputNumber("0")
        viewModel.inputNumber("5")
        viewModel.inputNumber("8")
        viewModel.inputNumber("3")
        viewModel.multiply()
        viewModel.reset()
        viewModel.reset()
        viewModel.equals()
        Assertions.assertEquals("", viewModel.history)
        Assertions.assertEquals(0.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun deleteAfterSomeCalculations() {
        viewModel.inputNumber("5")
        viewModel.inputNumber("2")
        viewModel.divide()
        viewModel.inputNumber("2")
        viewModel.plus()
        viewModel.inputNumber("1")
        viewModel.inputNumber("2")
        viewModel.inputNumber("3")
        viewModel.inputNumber("4")
        viewModel.back()
        viewModel.back()
        viewModel.separator()
        viewModel.inputNumber("9")
        viewModel.inputNumber("8")
        Assertions.assertEquals(12.98, viewModel.currentNumber.toDouble(), 1e-3)
    }

    @Test
    fun fullNumberDeleteInCalculation() = runTest {
        viewModel.inputNumber("1")
        viewModel.inputNumber("0")
        viewModel.inputNumber("0")
        viewModel.plus()
        viewModel.inputNumber("5")
        viewModel.inputNumber("0")
        viewModel.back()
        viewModel.back()
        viewModel.inputNumber("1")
        viewModel.inputNumber("2")
        viewModel.equals()
        Assertions.assertEquals(112.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun fullNumberDeleteInCalculation1() = runTest {
        viewModel.inputNumber("1")
        viewModel.inputNumber("0")
        viewModel.inputNumber("0")
        viewModel.plus()
        viewModel.inputNumber("5")
        viewModel.inputNumber("1")
        viewModel.back()
        viewModel.back()
        viewModel.inputNumber("1")
        viewModel.inputNumber("2")
        viewModel.equals()
        Assertions.assertEquals(112.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun shouldResetAfterEqual() = runTest {
        viewModel.inputNumber("1")
        viewModel.inputNumber("0")
        viewModel.separator()
        viewModel.inputNumber("5")
        viewModel.divide()
        viewModel.inputNumber("2")
        viewModel.equals()
        viewModel.inputNumber("1")
        Assertions.assertEquals(1.0, viewModel.currentNumber.toDouble(), 0.0)
    }

    @Test
    fun shouldRoundAfterDevice() = runTest {
        currency.digits = 1
        viewModel.setup(BigDecimal.ZERO, UUID.randomUUID(), false, NegativeSignUsage.DontCare)
        viewModel.inputNumber("8")
        viewModel.separator()
        viewModel.inputNumber("5")
        viewModel.divide()
        viewModel.inputNumber("4")
        viewModel.equals() //2.125
        Assertions.assertEquals(2.1, viewModel.currentNumber.toDouble(), 1e-2)
    }

    @Test
    fun shouldCalculateAfterMultipleOnPoint() = runTest {
        viewModel.setup(BigDecimal.ZERO, UUID.randomUUID(), false, NegativeSignUsage.DontCare)
        viewModel.inputNumber("1")
        viewModel.inputNumber("0")
        viewModel.multiply()
        viewModel.separator()
        viewModel.inputNumber("5")
        viewModel.equals()
        Assertions.assertEquals(5.0, viewModel.currentNumber.toDouble(), 1e-2)
    }

    @Test
    fun shouldGetFloatAfterSeparator() = runTest {
        viewModel.setup(BigDecimal.ZERO, UUID.randomUUID(), false, NegativeSignUsage.DontCare)
        viewModel.separator()
        viewModel.inputNumber("1")
        viewModel.inputNumber("7")
        Assertions.assertEquals(0.17, viewModel.currentNumber.toDouble(), 1e-2)
    }

    @Test
    fun shouldReplaceOperation() = runTest {
        viewModel.setup(BigDecimal.ZERO, UUID.randomUUID(), false, NegativeSignUsage.DontCare)
        viewModel.inputNumber("1")
        viewModel.inputNumber("7")
        viewModel.minus()
        viewModel.inputNumber("5")
        viewModel.divide()
        viewModel.plus()
        viewModel.multiply()
        viewModel.plus()
        viewModel.inputNumber("3")
        viewModel.equals()
        Assertions.assertEquals(15, viewModel.currentNumber.toInt())
    }

    @Test
    fun shouldPassDivisionByZeroWithoutInputingNumber() = runTest {
        viewModel.setup(BigDecimal.ZERO, UUID.randomUUID(), false, NegativeSignUsage.DontCare)
        viewModel.multiply()
        viewModel.divide()
        viewModel.equals()
    }

    @Test
    fun shouldPassDivisionByZero() = runTest {
        viewModel.setup(BigDecimal.ZERO, UUID.randomUUID(), false, NegativeSignUsage.DontCare)
        viewModel.inputNumber("0")
        viewModel.separator()
        viewModel.inputNumber("0")
        viewModel.inputNumber("0")
        viewModel.inputNumber("0")
        viewModel.multiply()
        viewModel.divide()
        viewModel.equals()
    }
}
