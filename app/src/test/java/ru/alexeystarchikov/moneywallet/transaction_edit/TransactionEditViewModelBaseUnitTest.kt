package ru.alexeystarchikov.moneywallet.transaction_edit

import android.database.Cursor
import androidx.lifecycle.SavedStateHandle
import com.benasher44.uuid.Uuid
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.HistoryScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModelBase
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
abstract class TransactionEditViewModelBaseUnitTest {
    protected lateinit var savedStateHandle: SavedStateHandle
    protected lateinit var transactionPreferenceAccessorMock: TransactionPreferenceAccessor
    protected lateinit var appPreferenceAccessorMock: ApplicationPreferenceAccessor
    protected lateinit var categoryDaoMock: CategoryDao
    protected lateinit var categoryUiModelFactoryMock: CategoryUiModelFactory
    protected lateinit var accountDaoMock: AccountDao
    protected lateinit var allAccountsFlow: MutableStateFlow<List<Account>>
    protected lateinit var tagDaoMock: TagDao
    protected lateinit var transactionDaoMock: TransactionDao
    protected lateinit var scheduledTransactionDaoMock: ScheduledTransactionDao
    protected lateinit var historyScheduledTransactionDaoMock: HistoryScheduledTransactionDao
    protected lateinit var currencyDaoMock: CurrencyDao
    protected lateinit var splitDataModelFactoryMock: SplitDataModelFactory
    protected lateinit var databaseMock: MoneyWalletDatabase
    protected lateinit var lastUsedAccountFlow: MutableStateFlow<Uuid?>
    protected lateinit var lastUsedProjectFlow: MutableStateFlow<Uuid?>
    protected lateinit var lastUsedCategoryFlow: MutableStateFlow<Uuid?>
    protected lateinit var lastUsedTransferAccountFlow: MutableStateFlow<Uuid?>
    protected lateinit var transactionAutoFillFlow: MutableStateFlow<Boolean>
    protected lateinit var autoCorrectAmount: MutableStateFlow<Boolean>
    protected lateinit var useLocationByDefault: MutableStateFlow<Boolean>

    protected lateinit var _sut: TransactionEditViewModelBase

    protected val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    open fun setup() {
        Dispatchers.setMain(testDispatcher)

        savedStateHandle = SavedStateHandle()

        transactionAutoFillFlow = MutableStateFlow(false)
        autoCorrectAmount = MutableStateFlow(true)
        useLocationByDefault = MutableStateFlow(true)
        transactionPreferenceAccessorMock = mockk<TransactionPreferenceAccessor> {
            every { autoCorrectAmountFlow } returns autoCorrectAmount
            every { useContactsFlow } returns flowOf(true)
            every { useLocationByDefaultFlow } returns useLocationByDefault
            every { generateTransactionNumberFlow } returns flowOf(false)
            every { fieldsOrderFlow } returns flowOf(emptyList())
            every { preserveDecimalsFlow } returns flowOf(true)
            every { transactionAutoFillFlow } returns this@TransactionEditViewModelBaseUnitTest.transactionAutoFillFlow
        }
        lastUsedAccountFlow = MutableStateFlow(null)
        lastUsedProjectFlow = MutableStateFlow(null)
        lastUsedCategoryFlow = MutableStateFlow(null)
        lastUsedTransferAccountFlow = MutableStateFlow(null)
        appPreferenceAccessorMock = mockk<ApplicationPreferenceAccessor> {
            every { lastUsedAccountIdFlow } returns lastUsedAccountFlow
            every { lastUsedTransferAccountIdFlow } returns lastUsedTransferAccountFlow
            every { lastUsedCategoryIdFlow } returns lastUsedCategoryFlow
            every { lastUsedProjectIdFlow } returns lastUsedProjectFlow
        }

        categoryUiModelFactoryMock = mockk<CategoryUiModelFactory> {
            every { from(any<Category>(), any<String>()) } answers {
                val category = firstArg<Category>()
                if (category.isIncome)
                    CategoryUiModel.IncomeCategoryUiModel(
                        Uuid.randomUUID(),
                        "inc",
                        secondArg() ?: "inc",
                        "inc::full"
                    )
                else
                    CategoryUiModel.ExpenseCategoryUiModel(
                        Uuid.randomUUID(),
                        "exp",
                        secondArg() ?: "exp",
                        "exp::full"
                    )
            }
        }

        tagDaoMock = mockk<TagDao> {
            every { allTagsFlow } returns flowOf(emptyList())
        }

        allAccountsFlow = MutableStateFlow(listOf(Account(balance = BigDecimal.ZERO)))
        accountDaoMock = mockk<AccountDao> {
            every { firstOpenId() } returns Uuid.randomUUID()
            every { all } returns allAccountsFlow
        }
        transactionDaoMock = mockk<TransactionDao> {
            every { getFlow(any<Uuid>()) } returns flowOf(null)
        }
        scheduledTransactionDaoMock = mockk<ScheduledTransactionDao>()
        historyScheduledTransactionDaoMock = mockk<HistoryScheduledTransactionDao>()
        currencyDaoMock = mockk<CurrencyDao> {
            every { getForAccount(any<Uuid>()) } returns null
            every { byId(any<Uuid>()) } returns flowOf(null)
        }
        categoryDaoMock = mockk<CategoryDao> {
            every { get(any<Uuid>()) } returns null
        }

        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { tagDao } returns tagDaoMock
            every { accountDao } returns accountDaoMock
            every { transactionDao } returns transactionDaoMock
            every { scheduledTransactionDao } returns scheduledTransactionDaoMock
            every { historyScheduledTransactionDao } returns historyScheduledTransactionDaoMock
            every { currencyDao } returns currencyDaoMock
            every { categoryDao } returns categoryDaoMock
            every { runInTransaction(any<Runnable>()) } answers {
                (firstArg() as Runnable).run()
            }
        }
        databaseMock = MoneyWalletDatabase(dbMock)

        splitDataModelFactoryMock = mockk<SplitDataModelFactory>()
    }

    @Nested
    inner class ExpenseCategoryAmount {
        @BeforeEach
        fun setup() {
            every { categoryDaoMock[any<Uuid>()] } returns Category(isIncome = false)
            savedStateHandle["amount"] = BigDecimal.ONE
        }

        @Test
        fun `should change amount sign to negative when category is expense`() = runTest {
            autoCorrectAmount.emit(true)

            _sut.categoryId = Uuid.randomUUID()

            Assertions.assertEquals(BigDecimal.ONE.negate(), _sut.amount)
        }

        @Test
        fun `should not change amount sign to negative when category is expense but not auto-correction`() =
            runTest {
                autoCorrectAmount.emit(false)

                _sut.categoryId = Uuid.randomUUID()

                Assertions.assertEquals(BigDecimal.ONE, _sut.amount)
            }
    }

    @Nested
    inner class NullCategoryAmount {
        @BeforeEach
        fun setup() {
            savedStateHandle["amount"] = BigDecimal.ONE
        }

        @Test
        fun `should not change amount sign to negative when category is null`() = runTest {
            autoCorrectAmount.emit(true)

            _sut.categoryId = Uuid.randomUUID()

            Assertions.assertEquals(BigDecimal.ONE, _sut.amount)
        }

        @Test
        fun `should not change amount sign to negative when category is null but not auto-correction`() =
            runTest {
                autoCorrectAmount.emit(false)

                _sut.categoryId = Uuid.randomUUID()

                Assertions.assertEquals(BigDecimal.ONE, _sut.amount)
            }
    }

    @Nested
    inner class TransferCategoryAmount {
        @ParameterizedTest
        @ValueSource(doubles = [1.0, -1.0])
        fun `should change not amount sign to negative for transfer`(value: Double) = runTest {
            autoCorrectAmount.emit(true)
            savedStateHandle["amount"] = BigDecimal(value)

            _sut.otherAccountId = Uuid.randomUUID()

            Assertions.assertEquals(BigDecimal(value), _sut.amount)
        }
    }

    @Nested
    inner class IncomeCategoryAmount {
        @BeforeEach
        fun setup() {
            every { categoryDaoMock[any<Uuid>()] } returns Category(isIncome = true)
            savedStateHandle["amount"] = BigDecimal.TEN.negate()

            CoroutineScope(testDispatcher).launch {
                _sut.category.collect {}
            }
        }

        @Test
        fun `should change amount sign to negative when category is income`() = runTest {
            autoCorrectAmount.emit(true)

            _sut.categoryId = Uuid.randomUUID()

            Assertions.assertEquals(BigDecimal.TEN, _sut.amount)
        }

        @Test
        fun `should not change amount sign to negative when category is income but not auto-correction`() =
            runTest {
                autoCorrectAmount.emit(false)

                _sut.categoryId = Uuid.randomUUID()

                Assertions.assertEquals(BigDecimal.TEN.negate(), _sut.amount)
            }
    }

    @Nested
    inner class OtherAmount {
        @Test
        fun `should set other-amount to transaction amount when changing category to transfer`() {
            val value = BigDecimal(45.76)
            _sut.amount = value
            _sut.otherAccountId = Uuid.randomUUID()

            Assertions.assertEquals(
                value,
                savedStateHandle.get<BigDecimal>("other-amount"),
                "should set other amount"
            )
        }

        @Test
        fun `should set other-amount to zero when setting category`() {
            _sut.amount = BigDecimal(564.77)
            _sut.otherAccountId = Uuid.randomUUID()
            _sut.categoryId = Uuid.randomUUID()

            Assertions.assertEquals(
                BigDecimal.ZERO,
                savedStateHandle.get<BigDecimal>("other-amount"),
                "should reset other amount"
            )
        }
    }

    @Nested
    inner class IsNegative {
        @Test
        fun `should be true for null category and zero amount`() {
            _sut.categoryId = null
            _sut.amount = BigDecimal.ZERO

            Assertions.assertTrue(_sut.isNegative)
        }

        @Test
        fun `should be true for negative amount`() {
            _sut.categoryId = null
            _sut.amount = BigDecimal(-3.2)

            Assertions.assertTrue(_sut.isNegative)
        }

        @Test
        fun `should be true for negative amount and income category`() {
            every { categoryDaoMock[any<Uuid>()] } returns Category(isIncome = true)
            _sut.categoryId = Uuid.randomUUID()
            _sut.amount = BigDecimal(-3.2)

            Assertions.assertTrue(_sut.isNegative)
        }

        @Test
        fun `should be true for negative amount and expense category`() {
            every { categoryDaoMock[any<Uuid>()] } returns Category(isIncome = false)
            _sut.categoryId = Uuid.randomUUID()
            _sut.amount = BigDecimal(-3.2)

            Assertions.assertTrue(_sut.isNegative)
        }

        @Test
        fun `should be false for positive amount`() {
            _sut.categoryId = null
            _sut.amount = BigDecimal(40.2)

            Assertions.assertFalse(_sut.isNegative)
        }

        @Test
        fun `should be false for positive amount and income category`() {
            every { categoryDaoMock[any<Uuid>()] } returns Category(isIncome = true)
            _sut.categoryId = Uuid.randomUUID()
            _sut.amount = BigDecimal(10.2)

            Assertions.assertFalse(_sut.isNegative)
        }

        @Test
        fun `should be false for positive amount and expense category`() {
            every { categoryDaoMock[any<Uuid>()] } returns Category(isIncome = false)
            _sut.categoryId = Uuid.randomUUID()
            _sut.amount = BigDecimal(10.2)

            Assertions.assertFalse(_sut.isNegative)
        }

        @Test
        fun `should be true for zero amount and expense category`() {
            every { categoryDaoMock[any<Uuid>()] } returns Category(isIncome = false)
            _sut.categoryId = Uuid.randomUUID()
            _sut.amount = BigDecimal.ZERO

            Assertions.assertTrue(_sut.isNegative)
        }

        @Test
        fun `should be false for zero amount and income category`() {
            every { categoryDaoMock[any<Uuid>()] } returns Category(isIncome = true)
            _sut.categoryId = Uuid.randomUUID()
            _sut.amount = BigDecimal.ZERO

            Assertions.assertFalse(_sut.isNegative)
        }
    }

    @Nested
    inner class PreferredCategoryId {
        @Test
        fun `should return current category if that was set`() = runTest {
            val id = Uuid.randomUUID()
            _sut.categoryId = id

            Assertions.assertEquals(id, _sut.preferredCategoryId.first())
        }

        @Test
        fun `should return current category (null) if this is a transfer`() = runTest {
            _sut.otherAccountId = Uuid.randomUUID()

            Assertions.assertNull(_sut.preferredCategoryId.first())
        }

        @Test
        fun `should retrieve category from preferences if current category is null and no transfer`() =
            runTest {
                _sut.categoryId = null
                _sut.otherAccountId = null

                _sut.preferredCategoryId.first()

                verify { appPreferenceAccessorMock.lastUsedCategoryIdFlow }
            }

        @Test
        fun `should return null when last used category is empty`() = runTest {
            _sut.categoryId = null
            _sut.otherAccountId = null

            Assertions.assertNull(_sut.preferredCategoryId.first())
        }

        @Test
        fun `should return last used category`() = runTest {
            val id = Uuid.randomUUID()
            lastUsedCategoryFlow.emit(id)
            _sut.categoryId = null
            _sut.otherAccountId = null

            Assertions.assertEquals(id, _sut.preferredCategoryId.first())
        }
    }

    @Nested
    inner class PreferredAccountId {
        @BeforeEach
        fun setup() {
            every { appPreferenceAccessorMock.lastUsedTransferAccountIdFlow } returns flowOf(
                emptyGuid()
            )
        }

        @Test
        fun `should return current transfer account if that was set`() = runTest {
            val id = Uuid.randomUUID()
            _sut.otherAccountId = id

            Assertions.assertEquals(id, _sut.preferredAccountId.first())
        }

        @Test
        fun `should return current transfer account (null) if this is a payment to category`() =
            runTest {
                _sut.categoryId = Uuid.randomUUID()

                Assertions.assertNull(_sut.preferredAccountId.first())
            }

        @Test
        fun `should retrieve account from preferences if current account is null and no transfer`() =
            runTest {
                _sut.categoryId = null
                _sut.otherAccountId = null

                _sut.preferredAccountId.first()

                verify { appPreferenceAccessorMock.lastUsedTransferAccountIdFlow }
            }

        @Test
        fun `should return null when last used account is empty`() = runTest {
            _sut.categoryId = null
            _sut.otherAccountId = null

            Assertions.assertNull(_sut.preferredAccountId.first())
        }

        @Test
        fun `should return null if last used account is empty`() = runTest {
            every { appPreferenceAccessorMock.lastUsedTransferAccountIdFlow } returns flowOf(
                emptyGuid()
            )

            _sut.categoryId = null
            _sut.otherAccountId = null

            Assertions.assertNull(_sut.preferredAccountId.first())
        }

        @Test
        fun `should return last used account`() = runTest {
            val id = Uuid.randomUUID()
            lastUsedTransferAccountFlow.emit(id)
            _sut.categoryId = null
            _sut.otherAccountId = null

            Assertions.assertEquals(id, _sut.preferredAccountId.first())
        }
    }

    @Nested
    inner class PreferredProjectId {
        @Test
        fun `should return current project account if that was set`() = runTest {
            val id = Uuid.randomUUID()
            _sut.projectId = id

            Assertions.assertEquals(id, _sut.preferredProjectId.first())
        }

        @Test
        fun `should retrieve project from preferences if current project is null and no transfer`() {
            _sut.projectId = null

            _sut.preferredProjectId

            verify { appPreferenceAccessorMock.lastUsedProjectIdFlow }
        }

        @Test
        fun `should return last used project`() = runTest {
            val id = Uuid.randomUUID()
            lastUsedProjectFlow.emit(id)
            _sut.projectId = null
            _sut.otherAccountId = null

            Assertions.assertEquals(id, _sut.preferredProjectId.first())
        }
    }

    @Nested
    inner class AccountId {
        @Test
        fun `should has number`() = runTest {
            savedStateHandle["number"] = "abc"

            val currentNumber = _sut.numberText.first()
            Assertions.assertEquals("abc", currentNumber)
        }

        @Test
        fun `should generate number`() = runTest {
            savedStateHandle["auto-generate-number"] = true
            every { transactionDaoMock.getLatestNumber(any<Uuid>()) } returns "101"

            _sut.accountId = Uuid.randomUUID()

            val currentNumber = _sut.numberText.first()
            Assertions.assertEquals("102", currentNumber)
        }

        @Test
        fun `should reset number when changing account`() = runTest {
            _sut.setNumber("123")

            _sut.accountId = Uuid.randomUUID()

            val currentNumber = _sut.numberText.first()
            Assertions.assertEquals("", currentNumber)
        }
    }

    @Nested
    inner class FillReceiverData {
        @BeforeEach
        fun setup() = runTest {
            transactionAutoFillFlow.emit(true)
        }

        @Test
        fun `should not get transaction when auto-fill disabled`() = runTest {
            transactionAutoFillFlow.emit(false)

            _sut.receiverId = Uuid.randomUUID()

            verify(exactly = 0) { transactionDaoMock.getLatestTransactionForReceiver(any<Uuid>()) }
        }

        @Test
        fun `should set account from transaction`() {
            val accountId = Uuid.randomUUID()
            every { transactionDaoMock.getLatestTransactionForReceiver(any<Uuid>()) } returns Transaction(
                accountId = accountId
            )
            every { transactionPreferenceAccessorMock.autoFillingFieldsFlow } returns flowOf("Account")
            val accounts = listOf(Account(id = accountId, balance = BigDecimal.ZERO))
            every { accountDaoMock.all() } returns accounts
            every { databaseMock.query(any<String>(), any<Array<Any>>()) } returns mockk<Cursor> {
                every { moveToNext() } returns false
            }

            _sut.receiverId = Uuid.randomUUID()

            Assertions.assertEquals(accountId, _sut.accountId)
        }

        @Test
        fun `should not set account from transaction when no such account`() {
            val accountId = Uuid.randomUUID()
            every { transactionDaoMock.getLatestTransactionForReceiver(any<Uuid>()) } returns Transaction(
                accountId = accountId
            )
            every { transactionPreferenceAccessorMock.autoFillingFieldsFlow } returns flowOf("Account")
            every { accountDaoMock.all() } returns emptyList()
            every { databaseMock.query(any<String>(), any<Array<Any>>()) } returns mockk<Cursor> {
                every { moveToNext() } returns false
            }

            _sut.receiverId = Uuid.randomUUID()

            Assertions.assertTrue(_sut.accountId.isEmpty())
        }
    }

    @Test
    fun `should use lastUsedAccountIdFlow for default account`() = runTest {
        val id1 = Uuid.randomUUID()
        val id2 = Uuid.randomUUID()
        allAccountsFlow.emit(
            listOf(
                Account(
                    id = id1,
                    balance = BigDecimal.ZERO
                ),
                Account(
                    id = id2,
                    balance = BigDecimal.ZERO
                )
            )
        )
        lastUsedAccountFlow.emit(id2)
        kotlinx.coroutines.delay(2000)

        Assertions.assertEquals(id2, _sut.account.first().id)
    }

    @Test
    fun `should use first account when account is empty`() = runTest {
        val id1 = Uuid.randomUUID()
        val id2 = Uuid.randomUUID()
        allAccountsFlow.emit(
            listOf(
                Account(
                    id = id1,
                    balance = BigDecimal.ZERO
                ),
                Account(
                    id = id2,
                    balance = BigDecimal.ZERO
                )
            )
        )
        lastUsedAccountFlow.emit(emptyGuid())
        kotlinx.coroutines.delay(1000)

        Assertions.assertEquals(id1, _sut.account.first().id)
    }

    @Test
    fun `should use unknown account when using not existing account`() = runTest {
        val id1 = Uuid.randomUUID()
        val id2 = Uuid.randomUUID()
        allAccountsFlow.emit(
            listOf(
                Account(
                    id = id1,
                    balance = BigDecimal.ZERO
                ),
                Account(
                    id = id2,
                    balance = BigDecimal.ZERO
                )
            )
        )
        savedStateHandle["account"] = Uuid.randomUUID()
        kotlinx.coroutines.delay(1000)

        Assertions.assertEquals(Account.UNKNOWN.name, _sut.account.first().name)
    }

    @Test
    fun `should use unknown account when no accounts`() = runTest {
        allAccountsFlow.emit(emptyList())
        savedStateHandle["account"] = Uuid.randomUUID()
        kotlinx.coroutines.delay(1000)

        Assertions.assertEquals(Account.UNKNOWN.name, _sut.account.first().name)
    }
}
