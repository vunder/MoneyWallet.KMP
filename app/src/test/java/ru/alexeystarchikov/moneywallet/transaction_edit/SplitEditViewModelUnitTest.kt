package ru.alexeystarchikov.moneywallet.transaction_edit

import androidx.lifecycle.SavedStateHandle
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.transaction_edit.application.SplitEditViewModel
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalUuidApi::class)
class SplitEditViewModelUnitTest {
    private lateinit var savedStateHandle: SavedStateHandle
    private lateinit var categoryDaoMock: CategoryDao
    private val autoCorrectAmount = MutableStateFlow(false)
    private lateinit var transactionPreferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var sut: SplitEditViewModel

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        savedStateHandle = SavedStateHandle()

        categoryDaoMock = mockk<CategoryDao> {
            every { get(any<Uuid>()) } returns null
        }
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

    @ParameterizedTest
    @ValueSource(doubles = [10.0, -10.0])
    fun `checkAmount should not change amount when autoCorrect is true and categoryId is null`(value: Double) =
        runTest {
            autoCorrectAmount.emit(true)

            savedStateHandle["a"] = BigDecimal(value)

            sut.checkAmount()

            Assertions.assertEquals(BigDecimal(value), sut.amount.value)
        }

    @ParameterizedTest
    @ValueSource(doubles = [10.0, -10.0])
    fun `checkAmount should not change amount when autoCorrect is false and categoryId is null`(
        value: Double
    ) = runTest {
        autoCorrectAmount.emit(false)
        savedStateHandle["a"] = BigDecimal(value)

        sut.checkAmount()

        Assertions.assertEquals(BigDecimal(value), sut.amount.value)
    }

    @ParameterizedTest
    @ValueSource(doubles = [10.0, -10.0])
    fun `checkAmount should change amount to negative when autoCorrect is true and category expense`(
        value: Double
    ) = runTest {
        autoCorrectAmount.emit(true)
        every { categoryDaoMock[any<Uuid>()] } returns Category(isIncome = false)

        savedStateHandle["a"] = BigDecimal(value)
        savedStateHandle["cid"] = Uuid.new()

        sut.checkAmount()

        Assertions.assertEquals(BigDecimal(value).abs().negate(), sut.amount.value)
    }

    @ParameterizedTest
    @ValueSource(doubles = [10.0, -10.0])
    fun `checkAmount should change amount to positive when autoCorrect is true and category income`(
        value: Double
    ) = runTest {
        autoCorrectAmount.emit(true)
        every { categoryDaoMock[any<Uuid>()] } returns Category(isIncome = true)

        savedStateHandle["a"] = BigDecimal(value)
        savedStateHandle["cid"] = Uuid.new()

        sut.checkAmount()

        Assertions.assertEquals(BigDecimal(value).abs(), sut.amount.value)
    }
}