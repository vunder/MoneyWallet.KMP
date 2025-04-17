package ru.alexeystarchikov.moneywallet.transaction_edit.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.InternalResourceApi
import org.jetbrains.compose.resources.StringResource
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.Location
import ru.alexeystarchikov.moneywallet.domain.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.convertToString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.LocationData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.NetworkResult
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfo
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoService
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoServiceFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptScanStatus
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitUiModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.convert
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class TransactionEditViewModelUnitTest : TransactionEditViewModelBaseUnitTest() {
    private lateinit var locationObserverMock: LocationObserver
    private lateinit var locationsFlow: MutableSharedFlow<Location>
    private lateinit var receiptInfoServiceMock: ReceiptInfoService
    private lateinit var memoProcessorMock: MemoProcessor
    private val fillSplitsFromReceipt = MutableStateFlow(false)
    private val fnsLogin = MutableStateFlow("")
    private val fnsPassword = MutableStateFlow("")

    private val sut: TransactionEditViewModel get() = _sut as TransactionEditViewModel

    @BeforeTest
    override fun setup() {
        super.setup()

        locationsFlow = MutableSharedFlow(1)
        locationObserverMock = mock<LocationObserver> {
            every { locations } returns locationsFlow
        }

        receiptInfoServiceMock = mock()
        val receiptInfoServiceFactory = mock<ReceiptInfoServiceFactory> {
            every { create() } returns receiptInfoServiceMock
        }

        memoProcessorMock = mock()

        runBlocking {
            fillSplitsFromReceipt.emit(false)
            fnsLogin.emit("")
            fnsPassword.emit("")
        }

        every { transactionPreferenceAccessorMock.fillSplitsFromReceiptFlow } returns fillSplitsFromReceipt
        every { transactionPreferenceAccessorMock.fnsLoginFlow } returns fnsLogin
        every { transactionPreferenceAccessorMock.fnsPasswordFlow } returns fnsPassword

        _sut = TransactionEditViewModel(
            savedStateHandle,
            databaseMock,
            transactionPreferenceAccessorMock,
            appPreferenceAccessorMock,
            locationObserverMock,
            categoryUiModelFactoryMock,
            splitDataModelFactoryMock,
            mock<SystemContactsProvider>(),
            mock(MockMode.autofill),
            receiptInfoServiceFactory,
            memoProcessorMock
        )
    }

    @Test
    fun `CanChangeUseLocationUnitTest - canChangeUseLocation should be false when creating transaction and cannot track location data`() =
        runTest {
            sut.setCanTrackLocation(false)

            val value = sut.canChangeUseLocation.first()

            assertFalse(value, "Should not be able to change useLocation")
        }

    @Test
    fun `CanChangeUseLocationUnitTest - canChangeUseLocation should be false when editing transaction and cannot track location data`() =
        runTest {
            sut.setId(Uuid.new())
            sut.setCanTrackLocation(false)

            val value = sut.canChangeUseLocation.first()

            assertFalse(value, "Should not be able to change useLocation")
        }

    @Test
    fun `CanChangeUseLocationUnitTest - canChangeUseLocation should be false when duplicating transaction and cannot track location data`() =
        runTest {
            sut.setId(Uuid.new())
            savedStateHandle["duplicate"] = true
            sut.setCanTrackLocation(false)

            val value = sut.canChangeUseLocation.first()

            assertFalse(value, "Should not be able to change useLocation")
        }

    @Test
    fun `CanChangeUseLocationUnitTest - canChangeUseLocation should be false when editing transaction and able to track location data`() =
        runTest {
            sut.setId(Uuid.new())
            sut.setCanTrackLocation(true)

            val value = sut.canChangeUseLocation.first()

            assertFalse(value, "Should not be able to change useLocation")
        }

    @Test
    fun `CanChangeUseLocationUnitTest - canChangeUseLocation should be true when creating transaction and able to track location data`() =
        runTest {
            sut.setCanTrackLocation(true)

            val value = sut.canChangeUseLocation.first()

            assertTrue(value, "Should be able to change useLocation")
        }

    @Test
    fun `CanChangeUseLocationUnitTest - canChangeUseLocation should be true when duplicating transaction and able to track location data`() =
        runTest {
            sut.setId(Uuid.new())
            savedStateHandle["duplicate"] = true
            sut.setCanTrackLocation(true)

            val value = sut.canChangeUseLocation.first()

            assertTrue(value, "Should be able to change useLocation")
        }

    @Test
    fun `CanChangeLocationUnitTest - NewTransaction - canChangeLocation should be false when creating transaction, cannot track and using location data`() =
        runTest {
            sut.setCanTrackLocation(false)
            sut.setUseLocation(true)

            val value = sut.canChangeLocation.first()

            assertFalse(value, "canChangeLocation should be false")
        }

    @Test
    fun `CanChangeLocationUnitTest - NewTransaction - canChangeLocation should be false when creating transaction, able to track and not using location data`() =
        runTest {
            sut.setCanTrackLocation(true)
            sut.setUseLocation(false)

            val value = sut.canChangeLocation.first()

            assertFalse(value, "canChangeLocation should be false")
        }

    @Test
    fun `CanChangeLocationUnitTest - NewTransaction - canChangeLocation should be false when creating transaction, cannot track and not using location data`() =
        runTest {
            sut.setCanTrackLocation(false)
            sut.setUseLocation(false)

            val value = sut.canChangeLocation.first()

            assertFalse(value, "canChangeLocation should be false")
        }

    @Test
    fun `CanChangeLocationUnitTest - NewTransaction - canChangeLocation should be true when creating transaction, able to track and using location data`() =
        runTest {
            sut.setCanTrackLocation(true)
            sut.setUseLocation(true)

            val value = sut.canChangeLocation.first()

            assertTrue(value, "canChangeLocation should be true")
        }

    @Test
    fun `CanChangeLocationUnitTest - DuplicationTransaction - canChangeLocation should be false when duplicating transaction, cannot track and using location data`() =
        runTest {
            sut.setId(Uuid.new())
            savedStateHandle["duplicate"] = true


            sut.setCanTrackLocation(false)
            sut.setUseLocation(true)

            val value = sut.canChangeLocation.first()

            assertFalse(value, "canChangeLocation should be false")
        }

    @Test
    fun `CanChangeLocationUnitTest - DuplicationTransaction - canChangeLocation should be false when duplicating transaction, able to track and not using location data`() =
        runTest {
            sut.setId(Uuid.new())
            savedStateHandle["duplicate"] = true


            sut.setCanTrackLocation(true)
            sut.setUseLocation(false)

            val value = sut.canChangeLocation.first()

            assertFalse(value, "canChangeLocation should be false")
        }

    @Test
    fun `CanChangeLocationUnitTest - DuplicationTransaction - canChangeLocation should be false when duplicating transaction, cannot track and not using location data`() =
        runTest {
            sut.setId(Uuid.new())
            savedStateHandle["duplicate"] = true


            sut.setCanTrackLocation(false)
            sut.setUseLocation(false)

            val value = sut.canChangeLocation.first()

            assertFalse(value, "canChangeLocation should be false")
        }

    @Test
    fun `CanChangeLocationUnitTest - DuplicationTransaction - canChangeLocation should be true when duplicating transaction, able to track and using location data`() =
        runTest {
            sut.setId(Uuid.new())
            savedStateHandle["duplicate"] = true


            sut.setCanTrackLocation(true)
            sut.setUseLocation(true)

            val value = sut.canChangeLocation.first()

            assertTrue(value, "canChangeLocation should be true")
        }

    @Test
    fun `CanChangeLocationUnitTest - CanChangeLocationForEditingUnitTest - canChangeLocation should be false when editing transaction, cannot track`() =
        runTest {
            sut.setId(Uuid.new())


            sut.setCanTrackLocation(false)

            val value = sut.canChangeLocation.first()

            assertFalse(value, "canChangeLocation should be false")
        }

    @Test
    fun `CanChangeLocationUnitTest - CanChangeLocationForEditingUnitTest - canChangeLocation should be false when editing transaction, able to track and removed location`() =
        runTest {
            sut.setId(Uuid.new())


            sut.setCanTrackLocation(true)
            sut.removeLocation()

            val value = sut.canChangeLocation.first()

            assertFalse(value, "canChangeLocation should be false")
        }

    @Test
    fun `CanChangeLocationUnitTest - CanChangeLocationForEditingUnitTest - canChangeLocation should be true when editing transaction, able track and manual location`() =
        runTest {
            sut.setId(Uuid.new())


            sut.setCanTrackLocation(true)
            sut.setManualLocation(.0, .0)

            val value = sut.canChangeLocation.first()

            assertTrue(value, "canChangeLocation should be true")
        }

    @Test
    fun `ResettingCurrentLocationValue - setUseLocation should reset location value when setting false value`() {
        savedStateHandle["location-data"] = LocationData.ManualValue(1.0, 1.0).convert()

        sut.setUseLocation(false)

        assertEquals(LocationData.NoLocation.convert(), savedStateHandle["location-data"])
    }

    @Test
    fun `ResettingCurrentLocationValue - setUseLocation should not reset location value when setting true value`() {
        savedStateHandle["location-data"] = LocationData.ManualValue(1.0, 1.0).convert()

        sut.setUseLocation(true)

        assertNotEquals(LocationData.NoLocation, savedStateHandle["location-data"])
        assertEquals(
            LocationData.ManualValue(1.0, 1.0).convert(),
            savedStateHandle["location-data"]
        )
    }

    @Test
    fun `ResettingCurrentLocationValue - setCanTrackLocation should reset location value when setting false value`() {
        savedStateHandle["location-data"] = LocationData.ManualValue(1.0, 1.0).convert()

        sut.setCanTrackLocation(false)

        assertEquals(LocationData.NoLocation.convert(), savedStateHandle["location-data"])
    }

    @Test
    fun `ResettingCurrentLocationValue - setCanTrackLocation should not reset location value when setting true value`() {
        savedStateHandle["location-data"] = LocationData.ManualValue(1.0, 1.0).convert()

        sut.setCanTrackLocation(true)

        assertNotEquals(LocationData.NoLocation, savedStateHandle["location-data"])
        assertEquals(
            LocationData.ManualValue(1.0, 1.0).convert(),
            savedStateHandle["location-data"]
        )
    }

    @OptIn(InternalResourceApi::class)
    @Test
    fun `ScanReceipt - handleReceiptInfo should set ReceiptError state for ReceiptInfo_Error`() =
        runTest {
            var status: ReceiptScanStatus? = null
            CoroutineScope(testDispatcher).launch {
                sut.receiptScanState.collect { status = it }
            }


            sut.handleReceiptInfo(ReceiptInfo.Error(StringResource("", "", emptySet())))

            assertIs<ReceiptScanStatus.ReceiptError>(status)
        }

    @Test
    fun `ScanReceipt - handleReceiptInfo should set date and amount`() = runTest {
        fillSplitsFromReceipt.emit(false)

        val date = LocalDateTime(2024, 1, 4, 17, 44)
        sut.handleReceiptInfo(ReceiptInfo.Success(date = date, amount = 75.3))

        assertEquals(
            date.toString(),
            savedStateHandle["date"]
        )
        assertEquals(BigDecimal.fromDouble(75.3).convertToString(), savedStateHandle["amount"])
    }

    @Test
    fun `ScanReceipt - handleReceiptInfo should error for empty login`() = runTest {
        var status: ReceiptScanStatus? = null
        CoroutineScope(testDispatcher).launch {
            sut.receiptScanState.collect { status = it }
        }


        fillSplitsFromReceipt.emit(true)
        fnsLogin.emit("")
        fnsPassword.emit("1")

        sut.handleReceiptInfo(ReceiptInfo.Success())

        assertEquals(ReceiptScanStatus.LoginDataError, status)
    }

    @Test
    fun `ScanReceipt - handleReceiptInfo should error for empty password`() = runTest {
        var status: ReceiptScanStatus? = null
        CoroutineScope(testDispatcher).launch {
            sut.receiptScanState.collect { status = it }
        }


        fillSplitsFromReceipt.emit(true)
        fnsLogin.emit("1")
        fnsPassword.emit("")

        sut.handleReceiptInfo(ReceiptInfo.Success())

        assertEquals(ReceiptScanStatus.LoginDataError, status)
    }

    @Test
    fun `ScanReceipt - handleReceiptInfo should error for empty login and password`() =
        runTest {
            var status: ReceiptScanStatus? = null
            CoroutineScope(testDispatcher).launch {
                sut.receiptScanState.collect { status = it }
            }


            fillSplitsFromReceipt.emit(true)
            fnsLogin.emit("")
            fnsPassword.emit("")

            sut.handleReceiptInfo(ReceiptInfo.Success())

            assertEquals(ReceiptScanStatus.LoginDataError, status)
        }

    @Test
    fun `ScanReceipt - handleReceiptInfo should raise SignIn error`() = runTest {
        var status: ReceiptScanStatus? = null
        CoroutineScope(testDispatcher).launch {
            sut.receiptScanState.collect { status = it }
        }


        fillSplitsFromReceipt.emit(true)
        fnsLogin.emit("1")
        fnsPassword.emit("1")
        everySuspend { receiptInfoServiceMock.login("1", "1") } returns NetworkResult.Error()

        sut.handleReceiptInfo(ReceiptInfo.Success())

        assertIs<ReceiptScanStatus.SignInError>(status)
    }

    @Test
    fun `ScanReceipt - handleReceiptInfo should raise GettingTicketError error`() = runTest {
        var status: ReceiptScanStatus? = null
        CoroutineScope(testDispatcher).launch {
            sut.receiptScanState.collect { status = it }
        }


        fillSplitsFromReceipt.emit(true)
        fnsLogin.emit("1")
        fnsPassword.emit("1")
        everySuspend {
            receiptInfoServiceMock.login(any<String>(), any<String>())
        } returns NetworkResult.Success("123")
        everySuspend {
            receiptInfoServiceMock.getTicket(
                "123",
                any<String>()
            )
        } returns NetworkResult.Error()

        sut.handleReceiptInfo(ReceiptInfo.Success())

        assertIs<ReceiptScanStatus.GettingTicketError>(status)
    }

    @Test
    fun `ScanReceipt - handleReceiptInfo should raise ReceiptNotFoundError error`() = runTest {
        var status: ReceiptScanStatus? = null
        CoroutineScope(testDispatcher).launch {
            sut.receiptScanState.collect { status = it }
        }


        fillSplitsFromReceipt.emit(true)
        fnsLogin.emit("1")
        fnsPassword.emit("1")
        everySuspend {
            receiptInfoServiceMock.login(
                any<String>(),
                any<String>()
            )
        } returns NetworkResult.Success("123")
        everySuspend {
            receiptInfoServiceMock.getTicket(
                any<String>(),
                any<String>()
            )
        } returns NetworkResult.Success("")

        sut.handleReceiptInfo(ReceiptInfo.Success())

        assertEquals(ReceiptScanStatus.ReceiptNotFoundError, status)
    }

    @Test
    fun `ScanReceipt - handleReceiptInfo should raise GettingReceiptError error`() = runTest {
        var status: ReceiptScanStatus? = null
        CoroutineScope(testDispatcher).launch {
            sut.receiptScanState.collect { status = it }
        }


        fillSplitsFromReceipt.emit(true)
        fnsLogin.emit("1")
        fnsPassword.emit("1")
        everySuspend {
            receiptInfoServiceMock.login(
                any<String>(),
                any<String>()
            )
        } returns NetworkResult.Success("123")
        everySuspend {
            receiptInfoServiceMock.getTicket(
                any<String>(),
                any<String>()
            )
        } returns NetworkResult.Success("321")
        everySuspend {
            receiptInfoServiceMock.getReceipt(
                "123",
                "321"
            )
        } returns NetworkResult.Error()

        sut.handleReceiptInfo(ReceiptInfo.Success())

        assertIs<ReceiptScanStatus.GettingReceiptError>(status)
    }

    @Test
    fun `EditAndExecute - should set transfer account and amount from the other transaction`() {
        val id = Uuid.new()
        everySuspend {
            memoProcessorMock.processTemplates(
                any<String>(),
                any<LocalDateTime>()
            )
        } calls { (x: String, _: LocalDateTime) -> x }
        everySuspend { scheduledTransactionDaoMock.getSplits(any<Uuid>()) } returns emptyList()
        everySuspend { currencyDaoMock.getForAccount(any<Uuid>()) } returns Currency.UNKNOWN
        everySuspend {
            splitDataModelFactoryMock.from(
                any<ScheduledSplit>(),
                any<Currency>(),
                any<SplitState>()
            )
        } calls { (_: ScheduledSplit, _: Currency, state: SplitState) ->
            SplitDataModel(
                state,
                SplitUiModel(id = Uuid.new(), amount = Amount.Unknown)
            )
        }
        everySuspend { tagDaoMock.getScheduledTags(any<Uuid>()) } returns emptyList()


        val otherId = Uuid.new()
        val otherAccountId = Uuid.new()
        everySuspend { scheduledTransactionDaoMock.get(id) } returns ScheduledTransaction(
            otherTransactionId = otherId
        )
        everySuspend { scheduledTransactionDaoMock.getOther(id) } returns ScheduledTransaction(
            amount = BigDecimal.fromDouble(17.4),
            accountId = otherAccountId
        )

        sut.editAndExecuteSchedule(id)

        assertEquals(otherAccountId, savedStateHandle.get<String>("other-account")?.toUUID())
        assertEquals(
            BigDecimal.fromDouble(17.4),
            savedStateHandle.get<String>("other-amount")?.convertToBigDecimal()
        )
    }

    @Test
    fun `EditAndExecute - should process memo with nextPayDate`() {
        val id = Uuid.new()
        everySuspend {
            memoProcessorMock.processTemplates(
                any<String>(),
                any<LocalDateTime>()
            )
        } calls { (x: String, _: LocalDateTime) -> x }
        everySuspend { scheduledTransactionDaoMock.getSplits(any<Uuid>()) } returns emptyList()
        everySuspend { currencyDaoMock.getForAccount(any<Uuid>()) } returns Currency.UNKNOWN
        everySuspend {
            splitDataModelFactoryMock.from(
                any<ScheduledSplit>(),
                any<Currency>(),
                any<SplitState>()
            )
        } calls { (_: ScheduledSplit, _: Currency, state: SplitState) ->
            SplitDataModel(
                state,
                SplitUiModel(id = Uuid.new(), amount = Amount.Unknown)
            )
        }
        everySuspend { tagDaoMock.getScheduledTags(any<Uuid>()) } returns emptyList()


        val transaction = ScheduledTransaction(
            nextPayDate = LocalDateTime(2024, 5, 2, 15, 45, 12),
            memo = "foo"
        )
        everySuspend { scheduledTransactionDaoMock.get(id) } returns transaction

        sut.editAndExecuteSchedule(id)

        verifySuspend {
            memoProcessorMock.processTemplates(
                transaction.memo,
                transaction.nextPayDate
            )
        }
    }

    @Test
    fun `EditAndExecute - should process splits memo with nextPayDate`() {
        val id = Uuid.new()
        everySuspend {
            memoProcessorMock.processTemplates(
                any<String>(),
                any<LocalDateTime>()
            )
        } calls { (x: String, _: LocalDateTime) -> x }
        everySuspend { scheduledTransactionDaoMock.getSplits(any<Uuid>()) } returns emptyList()
        everySuspend { currencyDaoMock.getForAccount(any<Uuid>()) } returns Currency.UNKNOWN
        everySuspend {
            splitDataModelFactoryMock.from(
                any<ScheduledSplit>(),
                any(),
                any()
            )
        } calls { (_: ScheduledSplit, _: Currency, state: SplitState) ->
            SplitDataModel(
                state,
                SplitUiModel(id = Uuid.new(), amount = Amount.Unknown)
            )
        }
        everySuspend { tagDaoMock.getScheduledTags(any<Uuid>()) } returns emptyList()


        val transaction = ScheduledTransaction(
            nextPayDate = LocalDateTime(2024, 5, 2, 15, 45, 12),
            memo = "foo"
        )
        everySuspend { scheduledTransactionDaoMock.get(id) } returns transaction
        everySuspend { scheduledTransactionDaoMock.getSplits(id) } returns listOf(
            ScheduledSplit(memo = "s"),
            ScheduledSplit(memo = "s"),
            ScheduledSplit(memo = "s")
        )

        sut.editAndExecuteSchedule(id)

        verifySuspend(VerifyMode.exactly(3)) {
            memoProcessorMock.processTemplates("s", transaction.nextPayDate)
        }
    }

    @Test
    fun `EditAndExecute - should have tags from scheduled transaction`() = runTest {
        val id = Uuid.new()
        everySuspend {
            memoProcessorMock.processTemplates(
                any<String>(),
                any<LocalDateTime>()
            )
        } calls { (x: String, _: LocalDateTime) -> x }
        everySuspend { scheduledTransactionDaoMock.getSplits(any<Uuid>()) } returns emptyList()
        everySuspend { currencyDaoMock.getForAccount(any<Uuid>()) } returns Currency.UNKNOWN
        everySuspend {
            splitDataModelFactoryMock.from(
                any<ScheduledSplit>(),
                any(),
                any()
            )
        } calls { (_: ScheduledSplit, _: Currency, state: SplitState) ->
            SplitDataModel(
                state,
                SplitUiModel(id = Uuid.new(), amount = Amount.Unknown)
            )
        }
        everySuspend { tagDaoMock.getScheduledTags(any<Uuid>()) } returns emptyList()


        everySuspend { scheduledTransactionDaoMock.get(id) } returns ScheduledTransaction()
        everySuspend { tagDaoMock.getScheduledTags(id) } returns listOf("t1", "t3")

        sut.editAndExecuteSchedule(id)

        assertContentEquals(arrayOf("t1", "t3"), sut.tags.first().toTypedArray())
    }

    @Test
    fun `AccountIdInTransaction - sourceAccount should be UNKNOWN when setting invalid account`() =
        runTest {
            sut.setAccountId(Uuid.new()).join()

            assertEquals(Account.UNKNOWN, _sut.sourceAccount.first().first)
        }

    @Test
    fun `AccountIdInTransaction - sourceAccount should be UNKNOWN when setting transaction with invalid account`() =
        runTest {
            every { transactionDaoMock.getFlow(any<Uuid>()) } returns flowOf(
                Transaction(
                    accountId = Uuid.new()
                )
            )

            sut.setId(Uuid.new())

            assertEquals(Account.UNKNOWN, _sut.sourceAccount.first().first)
        }

    @Test
    fun `AccountIdInTransaction - should mark changed when setting transaction with invalid account`() =
        runTest {
            allAccountsFlow.emit(emptyList())
            every { transactionDaoMock.getFlow(any<Uuid>()) } returns flowOf(
                Transaction(
                    accountId = Uuid.new()
                )
            )

            sut.setId(Uuid.new())

            assertTrue(_sut.hasChanges.first())
        }

    @Test
    fun `AccountIdInTransaction - should not mark changed when setting transaction with valid account`() =
        runTest {
            val account =
                Account(id = Uuid.new(), name = "Test account", balance = BigDecimal.ONE)
            allAccountsFlow.emit(listOf(account))
            every { transactionDaoMock.getFlow(any<Uuid>()) } returns flowOf(
                Transaction(
                    accountId = account.id
                )
            )

            sut.setId(Uuid.new())

            assertFalse(_sut.hasChanges.first())
        }

    @Test
    fun `should use lastUsedAccountIdFlow for default account`() = runTest {
        val id1 = Uuid.new()
        val id2 = Uuid.new()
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
        sut.setId(Uuid.new())
//        kotlinx.coroutines.delay(2000)

        assertEquals(id2, _sut.account.first().id)
    }

    @Test
    fun `should use first account when account is empty`() = runTest {
        val id1 = Uuid.new()
        everySuspend { accountDaoMock.firstOpenId() } returns id1

        val id2 = Uuid.new()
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
        sut.setId(Uuid.new())

        assertEquals(id1, _sut.account.first().id)
    }

    @Test
    fun `should use unknown account when using not existing account`() = runTest {
        val id1 = Uuid.new()
        val id2 = Uuid.new()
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
        savedStateHandle["account"] = Uuid.new().asString()
        sut.setId(Uuid.new())

        withContext(Dispatchers.Default) { delay(100) }

        assertEquals(Account.UNKNOWN.name, _sut.account.first().name)
    }

    @Test
    fun `should use unknown account when no accounts`() = runTest {
        allAccountsFlow.emit(emptyList())
        savedStateHandle["account"] = Uuid.new().asString()
        sut.setId(Uuid.new())
//        kotlinx.coroutines.delay(1000)

        withContext(Dispatchers.Default) {
            delay(100)
        }
        assertEquals(Account.UNKNOWN.name, _sut.account.first().name)
    }

    @Test
    fun `TransactionCreation - should generate number when creating new transaction and generateTransactionNumberFlow=true`() =
        runTest {
            generateTransactionNumber.emit(true)
            everySuspend { transactionDaoMock.getLatestNumber(any<Uuid>()) } returns "foo"

            sut.setId(Uuid.new())

            assertEquals("foo", sut.numberText.first())
        }

    @Test
    fun `TransactionCreation - should not have number when creating new transaction and generateTransactionNumberFlow=false`() =
        runTest {
            generateTransactionNumber.emit(false)
            everySuspend { transactionDaoMock.getLatestNumber(any<Uuid>()) } returns "foo"

            sut.setId(Uuid.new())

            assertEquals("", sut.numberText.first())
        }
}
