package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.SavedStateHandle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.map
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.HistoryScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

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
    protected lateinit var databaseMock: IMoneyWalletDatabase
    protected lateinit var lastUsedAccountFlow: MutableStateFlow<Uuid?>
    protected lateinit var lastUsedProjectFlow: MutableStateFlow<Uuid?>
    protected lateinit var lastUsedCategoryFlow: MutableStateFlow<Uuid?>
    protected lateinit var lastUsedTransferAccountFlow: MutableStateFlow<Uuid?>
    protected lateinit var transactionAutoFillFlow: MutableStateFlow<Boolean>
    protected lateinit var autoCorrectAmount: MutableStateFlow<Boolean>
    private lateinit var useLocationByDefault: MutableStateFlow<Boolean>
    protected lateinit var generateTransactionNumber: MutableStateFlow<Boolean>
    protected lateinit var fileManagerMock: FileManager
    protected lateinit var crashLoggerMock: CrashLogger

    protected lateinit var _sut: TransactionEditViewModelBase

    protected val testDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    open fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        savedStateHandle = SavedStateHandle()

        transactionAutoFillFlow = MutableStateFlow(false)
        autoCorrectAmount = MutableStateFlow(true)
        useLocationByDefault = MutableStateFlow(true)
        generateTransactionNumber = MutableStateFlow(false)
        transactionPreferenceAccessorMock = mock {
            every { autoCorrectAmountFlow } returns autoCorrectAmount
            every { useContactsFlow } returns flowOf(true)
            every { useLocationByDefaultFlow } returns useLocationByDefault
            every { generateTransactionNumberFlow } returns generateTransactionNumber
            every { fieldsOrderFlow } returns flowOf(emptyList())
            every { preserveDecimalsFlow } returns flowOf(true)
            every { transactionAutoFillFlow } returns this@TransactionEditViewModelBaseUnitTest.transactionAutoFillFlow
        }
        lastUsedAccountFlow = MutableStateFlow(null)
        lastUsedProjectFlow = MutableStateFlow(null)
        lastUsedCategoryFlow = MutableStateFlow(null)
        lastUsedTransferAccountFlow = MutableStateFlow(null)
        appPreferenceAccessorMock = mock {
            every { lastUsedAccountIdFlow } returns lastUsedAccountFlow
            every { lastUsedTransferAccountIdFlow } returns lastUsedTransferAccountFlow
            every { lastUsedCategoryIdFlow } returns lastUsedCategoryFlow
            every { lastUsedProjectIdFlow } returns lastUsedProjectFlow
        }

        categoryUiModelFactoryMock = mock {
            every {
                from(
                    any<Category>(),
                    any()
                )
            } calls { (category: Category, source: String?) ->
                if (category.isIncome)
                    CategoryUiModel.IncomeCategoryUiModel(
                        Uuid.new(),
                        "inc",
                        source ?: "inc",
                        "inc::full"
                    )
                else
                    CategoryUiModel.ExpenseCategoryUiModel(
                        Uuid.new(),
                        "exp",
                        source ?: "exp",
                        "exp::full"
                    )
            }
        }

        tagDaoMock = mock {
            every { allTagsFlow } returns flowOf(emptyList())
        }

        allAccountsFlow = MutableStateFlow(listOf(Account(balance = BigDecimal.ZERO)))
        accountDaoMock = mock {
            everySuspend { firstOpenId() } returns Uuid.new()
            every { all } returns allAccountsFlow
        }
        transactionDaoMock = mock {
            everySuspend { get(any()) } returns null
            everySuspend { getImages(any()) } returns emptyList()
        }
        scheduledTransactionDaoMock = mock(MockMode.autofill)
        historyScheduledTransactionDaoMock = mock(MockMode.autofill)
        currencyDaoMock = mock {
            everySuspend { getForAccount(any()) } returns null
            every { byId(any()) } returns flowOf(null)
        }
        categoryDaoMock = mock {
            every { getFlow(any<Uuid>()) } returns flowOf(null)
        }

        databaseMock = mock {
            every { tagDao } returns tagDaoMock
            every { accountDao } returns accountDaoMock
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { transactionDao } returns transactionDaoMock
            every { scheduledTransactionDao } returns scheduledTransactionDaoMock
            every { historyScheduledTransactionDao } returns historyScheduledTransactionDaoMock
            every { currencyDao } returns currencyDaoMock
            every { categoryDao } returns categoryDaoMock
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body.invoke() }
        }

        splitDataModelFactoryMock = mock()

        fileManagerMock = mock {
            every { getCachePath(any(), any()) } calls { (name: String) -> Path("cache", name) }
            every { listFiles(any()) } returns emptyList()
        }
        crashLoggerMock = mock()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ExpenseCategoryAmount - should change amount sign to negative when category is expense`() =
        runTest {
            every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = false))
            savedStateHandle["amount"] = BigDecimal.ONE.convertToString()

            autoCorrectAmount.emit(true)

            _sut.setCategoryId(Uuid.new()).join()

            assertEquals(BigDecimal.ONE.negate(), _sut.amount)
        }

    @Test
    fun `ExpenseCategoryAmount - should not change amount sign to negative when category is expense but not auto-correction`() =
        runTest {
            every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = false))
            savedStateHandle["amount"] = BigDecimal.ONE.convertToString()

            autoCorrectAmount.emit(false)

            _sut.setCategoryId(Uuid.new()).join()

            assertEquals(BigDecimal.ONE, _sut.amount)
        }

    @Test
    fun `NullCategoryAmount - should not change amount sign to negative when category is null`() =
        runTest {
            savedStateHandle["amount"] = BigDecimal.ONE.convertToString()

            autoCorrectAmount.emit(true)

            _sut.setCategoryId(Uuid.new()).join()

            assertEquals(BigDecimal.ONE, _sut.amount)
        }

    @Test
    fun `NullCategoryAmount - should not change amount sign to negative when category is null but not auto-correction`() =
        runTest {
            savedStateHandle["amount"] = BigDecimal.ONE.convertToString()

            autoCorrectAmount.emit(false)

            _sut.setCategoryId(Uuid.new()).join()

            assertEquals(BigDecimal.ONE, _sut.amount)
        }

    @Test
    fun `TransferCategoryAmount - should change not amount sign to negative for transfer`() =
        runTest {
            savedStateHandle["amount"] = BigDecimal.ONE.convertToString()

            listOf(1.0, -1.0).forEach { value ->
                autoCorrectAmount.emit(true)
                savedStateHandle["amount"] = BigDecimal.fromDouble(value).convertToString()

                _sut.otherAccountId = Uuid.new()

                assertEquals(BigDecimal.fromDouble(value), _sut.amount)
            }
        }

    @Test
    fun `IncomeCategoryAmount - should change amount sign to negative when category is income`() =
        runTest {
            every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = true))
            savedStateHandle["amount"] = BigDecimal.TEN.negate().convertToString()

            CoroutineScope(testDispatcher).launch {
                _sut.category.collect {}
            }

            autoCorrectAmount.emit(true)

            _sut.setCategoryId(Uuid.new()).join()

            assertEquals(BigDecimal.TEN, _sut.amount)
        }

    @Test
    fun `IncomeCategoryAmount - should not change amount sign to negative when category is income but not auto-correction`() =
        runTest {
            every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = true))
            savedStateHandle["amount"] = BigDecimal.TEN.negate().convertToString()

            CoroutineScope(testDispatcher).launch {
                _sut.category.collect {}
            }

            autoCorrectAmount.emit(false)

            _sut.setCategoryId(Uuid.new()).join()

            assertEquals(BigDecimal.TEN.negate(), _sut.amount)
        }

//    @Test
//    fun `OtherAmount - should set other-amount to transaction amount when changing category to transfer`() {
//        val value = BigDecimal.fromDouble(45.76)
//        _sut.amount = value
//        _sut.otherAccountId = Uuid.new()
//
//        assertEquals(
//            value,
//            savedStateHandle.get<String>("other-amount")?.convertToBigDecimal(),
//            "should set other amount"
//        )
//    }

    @Test
    fun `OtherAmount - should set other-amount to null when changing category to transfer`() {
        savedStateHandle["other-amount"] = BigDecimal.TEN.convertToString()
        val value = BigDecimal.fromDouble(45.76)
        _sut.amount = value

        _sut.otherAccountId = Uuid.new()

        assertNull(
            savedStateHandle.get<String>("other-amount"),
            "should set other amount to null"
        )
    }

    @Test
    fun `OtherAmount - should set other-amount to zero when setting category`() = runTest {
        _sut.amount = BigDecimal.fromDouble(564.77)
        _sut.otherAccountId = Uuid.new()
        _sut.setCategoryId(Uuid.new()).join()

        assertEquals(
            BigDecimal.ZERO,
            savedStateHandle.get<String>("other-amount")?.convertToBigDecimal(),
            "should reset other amount"
        )
    }

    @Test
    fun `IsNegative - should be true for null category and zero amount`() = runTest {
        _sut.setCategoryId(null).join()
        _sut.amount = BigDecimal.ZERO

        assertTrue(_sut.isNegative)
    }

    @Test
    fun `IsNegative - should be true for negative amount`() = runTest {
        _sut.setCategoryId(null).join()
        _sut.amount = BigDecimal.fromDouble(-3.2)

        assertTrue(_sut.isNegative)
    }

    @Test
    fun `IsNegative - should be true for negative amount and income category`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = true))
        _sut.setCategoryId(Uuid.new()).join()
        _sut.amount = BigDecimal.fromDouble(-3.2)

        withContext(Dispatchers.Default) {
            delay(100.milliseconds)
        }
        assertTrue(_sut.isNegative)
    }

    @Test
    fun `IsNegative - should be true for negative amount and expense category`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = false))
        _sut.setCategoryId(Uuid.new()).join()
        _sut.amount = BigDecimal.fromDouble(-3.2)

        assertTrue(_sut.isNegative)
    }

    @Test
    fun `IsNegative - should be false for positive amount`() = runTest {
        _sut.setCategoryId(null).join()
        _sut.amount = BigDecimal.fromDouble(40.2)

        withContext(Dispatchers.Default) {
            delay(100.milliseconds)
        }
        assertFalse(_sut.isNegative)
    }

    @Test
    fun `IsNegative - should be false for positive amount and income category`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = true))
        _sut.setCategoryId(Uuid.new()).join()
        _sut.amount = BigDecimal.fromDouble(10.2)

        withContext(Dispatchers.Default) {
            delay(100.milliseconds)
        }
        assertFalse(_sut.isNegative)
    }

    @Test
    fun `IsNegative - should be false for positive amount and expense category`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = false))
        _sut.setCategoryId(Uuid.new()).join()
        _sut.amount = BigDecimal.fromDouble(10.2)

        withContext(Dispatchers.Default) {
            delay(100.milliseconds)
        }
        assertFalse(_sut.isNegative)
    }

    @Test
    fun `IsNegative - should be true for zero amount and expense category`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = false))
        _sut.setCategoryId(Uuid.new()).join()
        _sut.amount = BigDecimal.ZERO

        withContext(Dispatchers.Default) {
            delay(100.milliseconds)
        }
        assertTrue(_sut.isNegative)
    }

    @Test
    fun `IsNegative - should be false for zero amount and income category`() = runTest {
        every { categoryDaoMock.getFlow(any<Uuid>()) } returns flowOf(Category(isIncome = true))
        _sut.setCategoryId(Uuid.new()).join()
        _sut.amount = BigDecimal.ZERO

        withContext(Dispatchers.Default) {
            delay(100.milliseconds)
        }
        assertFalse(_sut.isNegative)
    }

    @Test
    fun `PreferredCategoryId - should return current category if that was set`() = runTest {
        val id = Uuid.new()
        _sut.setCategoryId(id).join()

        assertEquals(id, _sut.preferredCategoryId.first())
    }

    @Test
    fun `PreferredCategoryId - should return current category=null if this is a transfer`() =
        runTest {
            _sut.otherAccountId = Uuid.new()

            assertNull(_sut.preferredCategoryId.first())
        }

    @Test
    fun `PreferredCategoryId - should retrieve category from preferences if current category is null and no transfer`() =
        runTest {
            _sut.setCategoryId(null).join()
            _sut.otherAccountId = null

            _sut.preferredCategoryId.first()

            verify { appPreferenceAccessorMock.lastUsedCategoryIdFlow }
        }

    @Test
    fun `PreferredCategoryId - should return null when last used category is empty`() =
        runTest {
            _sut.setCategoryId(null).join()
            _sut.otherAccountId = null

            assertNull(_sut.preferredCategoryId.first())
        }

    @Test
    fun `PreferredCategoryId - should return last used category`() = runTest {
        val id = Uuid.new()
        lastUsedCategoryFlow.emit(id)
        _sut.setCategoryId(null).join()
        _sut.otherAccountId = null

        assertEquals(id, _sut.preferredCategoryId.first())
    }

    @Test
    fun `PreferredAccountId - should return current transfer account if that was set`() =
        runTest {
            every { appPreferenceAccessorMock.lastUsedTransferAccountIdFlow } returns flowOf(
                emptyGuid()
            )

            val id = Uuid.new()
            _sut.otherAccountId = id

            assertEquals(id, _sut.preferredAccountId.first())
        }

    @Test
    fun `PreferredAccountId - should return current transfer account=null= if this is a payment to category`() =
        runTest {
            every { appPreferenceAccessorMock.lastUsedTransferAccountIdFlow } returns flowOf(
                emptyGuid()
            )

            _sut.setCategoryId(Uuid.new()).join()

            assertNull(_sut.preferredAccountId.first())
        }

    @Test
    fun `PreferredAccountId - should retrieve account from preferences if current account is null and no transfer`() =
        runTest {
            every { appPreferenceAccessorMock.lastUsedTransferAccountIdFlow } returns flowOf(
                emptyGuid()
            )

            _sut.setCategoryId(null).join()
            _sut.otherAccountId = null

            _sut.preferredAccountId.first()

            verify { appPreferenceAccessorMock.lastUsedTransferAccountIdFlow }
        }

    @Test
    fun `PreferredAccountId - should return null when last used account is empty`() = runTest {
        every { appPreferenceAccessorMock.lastUsedTransferAccountIdFlow } returns flowOf(
            emptyGuid()
        )

        _sut.setCategoryId(null).join()
        _sut.otherAccountId = null

        assertNull(_sut.preferredAccountId.first())
    }

    @Test
    fun `PreferredAccountId - should return null if last used account is empty`() = runTest {
        every { appPreferenceAccessorMock.lastUsedTransferAccountIdFlow } returns flowOf(
            emptyGuid()
        )

        _sut.setCategoryId(null).join()
        _sut.otherAccountId = null

        assertNull(_sut.preferredAccountId.first())
    }

    @Test
    fun `PreferredAccountId - should return last used account`() = runTest {
        every { appPreferenceAccessorMock.lastUsedTransferAccountIdFlow } returns flowOf(
            emptyGuid()
        )

        val id = Uuid.new()
        lastUsedTransferAccountFlow.emit(id)
        _sut.setCategoryId(null).join()
        _sut.otherAccountId = null

        assertEquals(id, _sut.preferredAccountId.first())
    }

    @Test
    fun `PreferredProjectId - should return current project account if that was set`() =
        runTest {
            val id = Uuid.new()
            _sut.projectId = id

            assertEquals(id, _sut.preferredProjectId.first())
        }

    @Test
    fun `PreferredProjectId - should retrieve project from preferences if current project is null and no transfer`() {
        _sut.projectId = null

        _sut.preferredProjectId

        verify { appPreferenceAccessorMock.lastUsedProjectIdFlow }
    }

    @Test
    fun `PreferredProjectId - should return last used project`() = runTest {
        val id = Uuid.new()
        lastUsedProjectFlow.emit(id)
        _sut.projectId = null
        _sut.otherAccountId = null

        assertEquals(id, _sut.preferredProjectId.first())
    }

    @Test
    fun `AccountId - should has number`() = runTest {
        savedStateHandle["number"] = "abc"

        val currentNumber = _sut.numberText.first()
        assertEquals("abc", currentNumber)
    }

    @Test
    fun `AccountId - should generate number`() = runTest {
        savedStateHandle["auto-generate-number"] = true
        everySuspend { transactionDaoMock.getLatestNumber(any()) } returns "101"

        _sut.setAccountId(Uuid.new()).join()

        val currentNumber = _sut.numberText.first()
        assertEquals("102", currentNumber)
    }

    @Test
    fun `AccountId - should generate long number`() = runTest {
        savedStateHandle["auto-generate-number"] = true
        everySuspend { transactionDaoMock.getLatestNumber(any()) } returns "8032689064"

        _sut.setAccountId(Uuid.new()).join()
        withContext(Dispatchers.Default) {
            delay(100.milliseconds)
        }

        val currentNumber = _sut.numberText.first()
        assertEquals("8032689065", currentNumber)
    }

    @Test
    fun `AccountId - should reset number when changing account`() = runTest {
        _sut.setNumber("123")

        _sut.setAccountId(Uuid.new()).join()

        val currentNumber = _sut.numberText.first()
        assertEquals("", currentNumber)
    }

    @Test
    fun `FillReceiverData - should not get transaction when auto-fill disabled`() = runTest {
        transactionAutoFillFlow.emit(true)

        transactionAutoFillFlow.emit(false)

        _sut.setReceiverId(Uuid.new()).join()

        verifySuspend(VerifyMode.not) {
            transactionDaoMock.getLatestTransactionForReceiver(
                any()
            )
        }
    }

    @Test
    fun `FillReceiverData - should set account from transaction`() = runTest {
        transactionAutoFillFlow.emit(true)

        val accountId = Uuid.new()
        everySuspend { transactionDaoMock.getLatestTransactionForReceiver(any()) } returns Transaction(
            accountId = accountId
        )
        every { transactionPreferenceAccessorMock.autoFillingFieldsFlow } returns flowOf("Account")
        val accounts = listOf(Account(id = accountId, balance = BigDecimal.ZERO))
        everySuspend { accountDaoMock.all() } returns accounts
        everySuspend { tagDaoMock.getTags(any()) } returns emptyList()

        _sut.setReceiverId(Uuid.new()).join()

        assertEquals(accountId, _sut.accountId)
    }

    @Test
    fun `FillReceiverData - should not set account from transaction when no such account`() =
        runTest {
            transactionAutoFillFlow.emit(true)

            val accountId = Uuid.new()
            everySuspend { transactionDaoMock.getLatestTransactionForReceiver(any()) } returns Transaction(
                accountId = accountId
            )
            every { transactionPreferenceAccessorMock.autoFillingFieldsFlow } returns flowOf("Account")
            everySuspend { accountDaoMock.all() } returns emptyList()
            everySuspend { tagDaoMock.getTags(any()) } returns emptyList()

            _sut.setReceiverId(Uuid.new()).join()

            assertTrue(_sut.accountId.isEmpty())
        }

    @Test
    fun `FillReceiverData - should set tags from transaction`() = runTest {
        transactionAutoFillFlow.emit(true)

        val accountId = Uuid.new()
        everySuspend { transactionDaoMock.getLatestTransactionForReceiver(any()) } returns Transaction(
            accountId = accountId
        )
        every { transactionPreferenceAccessorMock.autoFillingFieldsFlow } returns flowOf("Tags")
        everySuspend { tagDaoMock.getTags(any()) } returns listOf("1", "Foo")

        _sut.setReceiverId(Uuid.new()).join()

        assertContentEquals(listOf("1", "Foo"), _sut.tags.first())
    }

    @Test
    fun `FillReceiverData - should set tags from transaction when all fields are filling`() =
        runTest {
            transactionAutoFillFlow.emit(true)

            val accountId = Uuid.new()
            everySuspend { transactionDaoMock.getLatestTransactionForReceiver(any()) } returns Transaction(
                accountId = accountId
            )
            every { transactionPreferenceAccessorMock.autoFillingFieldsFlow } returns flowOf("AllFields")
            everySuspend { accountDaoMock.all() } returns emptyList()
            everySuspend { transactionDaoMock.getSplits(any()) } returns emptyList()
            everySuspend { tagDaoMock.getTags(any()) } returns listOf("All tags", "sample")

            _sut.setReceiverId(Uuid.new()).join()

            assertContentEquals(listOf("All tags", "sample"), _sut.tags.first())
        }

    @Test
    fun `FillReceiverData - should not set tags from transaction when tags fill disabled`() =
        runTest {
            transactionAutoFillFlow.emit(true)

            val accountId = Uuid.new()
            everySuspend { transactionDaoMock.getLatestTransactionForReceiver(any()) } returns Transaction(
                accountId = accountId
            )
            every { transactionPreferenceAccessorMock.autoFillingFieldsFlow } returns flowOf("Foo")
            everySuspend { tagDaoMock.getTags(any()) } returns listOf("1", "Foo")

            _sut.setReceiverId(Uuid.new()).join()

            assertTrue(_sut.tags.first().isEmpty())
        }

    private suspend fun setupSplits(amount: String, vararg splitAmounts: String) {
        val accountId = Uuid.new()
        allAccountsFlow.value = listOf(Account(id = accountId, balance = BigDecimal.ZERO))
        every { currencyDaoMock.byId(any()) } returns flowOf(Currency(digits = 2))
        every { categoryUiModelFactoryMock.from(null, any()) } returns CategoryUiModel.Empty
        _sut.setAccountId(accountId).join()
        _sut.amount = BigDecimal.parseString(amount)
        splitAmounts.forEach { _sut.editSplit(null, null, null, BigDecimal.parseString(it), "").join() }
        awaitSplits { it.size == splitAmounts.size }
    }

    // editSplit runs on Dispatchers.IO outside the test scheduler, so wait on real time
    private suspend fun awaitSplits(predicate: (List<BigDecimal>) -> Boolean): List<BigDecimal> =
        withContext(Dispatchers.Default) {
            withTimeout(5.seconds) {
                _sut.splits.map { l -> l.map { it.amount.value } }.first(predicate)
            }
        }

    @Test
    fun `ShareSplit - should share non-divisible remainder over three splits`() = runTest {
        setupSplits("37", "10", "10", "10")

        _sut.shareSplit().join()

        val result = awaitSplits { l -> l.none { it.compareTo(BigDecimal.TEN) == 0 } }
        assertEquals(listOf("12.33", "12.33", "12.34"), result.map { it.toStringExpanded() })
        assertEquals(0, result.reduce { a, b -> a + b }.compareTo(BigDecimal.fromInt(37)))
    }

    @Test
    fun `ShareSplit - should share divisible remainder equally`() = runTest {
        setupSplits("36", "10", "10", "10")

        _sut.shareSplit().join()

        val result = awaitSplits { l -> l.none { it.compareTo(BigDecimal.TEN) == 0 } }
        assertTrue(result.all { it.compareTo(BigDecimal.fromInt(12)) == 0 })
    }

    @Test
    fun `ShareSplit - should reduce splits when split sum exceeds amount`() = runTest {
        setupSplits("15", "10", "10")

        _sut.shareSplit().join()

        val result = awaitSplits { l -> l.none { it.compareTo(BigDecimal.TEN) == 0 } }
        assertTrue(result.all { it.compareTo(BigDecimal.fromDouble(7.5)) == 0 })
    }

    @Test
    fun `ShareSplit - should keep splits when no remainder`() = runTest {
        setupSplits("20", "10", "10")

        _sut.shareSplit().join()

        val result = awaitSplits { true }
        assertTrue(result.all { it.compareTo(BigDecimal.TEN) == 0 })
    }
}
