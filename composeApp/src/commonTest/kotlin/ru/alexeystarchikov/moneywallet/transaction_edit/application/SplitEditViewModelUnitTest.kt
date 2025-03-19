package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.SavedStateHandle
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.transaction_edit.application.SplitEditViewModel
import java.math.BigDecimal
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class SplitEditViewModelUnitTest {
    private lateinit var savedStateHandle: SavedStateHandle
    private lateinit var categoryDaoMock: CategoryDao
    private val autoCorrectAmount = MutableStateFlow(false)
    private lateinit var transactionPreferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var sut: SplitEditViewModel

    @BeforeTest
    fun setup() {
        savedStateHandle = SavedStateHandle()

        categoryDaoMock = mockk<CategoryDao>(relaxed = true)
        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { categoryDao } returns categoryDaoMock
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        transactionPreferenceAccessorMock = mockk<TransactionPreferenceAccessor> {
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

                savedStateHandle["a"] = BigDecimal(value)

                sut.checkAmount {}.join()

                assertEquals(BigDecimal(value), sut.amount.value)
            }
        }

    @Test
    fun `checkAmount should not change amount when autoCorrect is false and categoryId is null`() =
        runTest {
            autoCorrectAmount.emit(false)
            listOf(10.0, -10.0).forEach { value ->
                savedStateHandle["a"] = BigDecimal(value)

                sut.checkAmount {}.join()

                assertEquals(BigDecimal(value), sut.amount.value)
            }
        }

    @Test
    fun `checkAmount should change amount to negative when autoCorrect is true and category expense`() =
        runTest {
            listOf(10.0, -10.0).forEach { value ->
                autoCorrectAmount.emit(true)
                every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = false))

                savedStateHandle["a"] = BigDecimal(value)
                savedStateHandle["cid"] = Uuid.new()

                sut.checkAmount {}.join()

                assertEquals(BigDecimal(value).abs().negate(), sut.amount.value)
            }
        }

    @Test
    fun `checkAmount should change amount to positive when autoCorrect is true and category income`() =
        runTest {
            listOf(10.0, -10.0).forEach { value ->
                autoCorrectAmount.emit(true)
                every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = true))

                savedStateHandle["a"] = BigDecimal(value)
                savedStateHandle["cid"] = Uuid.new()

                sut.checkAmount {}.join()

                assertEquals(BigDecimal(value).abs(), sut.amount.value)
            }
        }
}