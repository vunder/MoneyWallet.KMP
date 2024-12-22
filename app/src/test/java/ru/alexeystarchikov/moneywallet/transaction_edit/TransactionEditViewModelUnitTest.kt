package ru.alexeystarchikov.moneywallet.transaction_edit

import android.location.Location
import com.benasher44.uuid.Uuid
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.LocationData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.NetworkResult
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoService
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoServiceFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptScanStatus
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitUiModel
import java.math.BigDecimal
import java.util.UUID

class TransactionEditViewModelUnitTest : TransactionEditViewModelBaseUnitTest() {
    private lateinit var locationObserverMock: LocationObserver
    private lateinit var locationsFlow: MutableSharedFlow<Location>
    private lateinit var receiptInfoServiceMock: ReceiptInfoService
    private lateinit var memoProcessorMock: MemoProcessor
    private val fillSplitsFromReceipt = MutableStateFlow(false)
    private val fnsLogin = MutableStateFlow("")
    private val fnsPassword = MutableStateFlow("")

    private val sut: TransactionEditViewModel get() = _sut as TransactionEditViewModel

    @BeforeEach
    override fun setup() {
        super.setup()

        locationsFlow = MutableSharedFlow(1)
        locationObserverMock = mockk<LocationObserver> {
            every { locations } returns locationsFlow
        }

        receiptInfoServiceMock = mockk()
        val receiptInfoServiceFactory = mockk<ReceiptInfoServiceFactory> {
            every { create() } returns receiptInfoServiceMock
        }

        memoProcessorMock = mockk()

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
            mockk<SystemContactsProvider>(),
            receiptInfoServiceFactory,
            memoProcessorMock
        )
    }

    @Nested
    inner class CanChangeUseLocationUnitTest {
        @Test
        fun `canChangeUseLocation should be false when creating transaction and cannot track location data`() =
            runTest {
                sut.setCanTrackLocation(false)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertFalse(value, "Should not be able to change useLocation")
            }

        @Test
        fun `canChangeUseLocation should be false when editing transaction and cannot track location data`() =
            runTest {
                sut.setId(Uuid.randomUUID())
                sut.setCanTrackLocation(false)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertFalse(value, "Should not be able to change useLocation")
            }

        @Test
        fun `canChangeUseLocation should be false when duplicating transaction and cannot track location data`() =
            runTest {
                sut.setId(Uuid.randomUUID())
                savedStateHandle["duplicate"] = true
                sut.setCanTrackLocation(false)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertFalse(value, "Should not be able to change useLocation")
            }

        @Test
        fun `canChangeUseLocation should be false when editing transaction and able to track location data`() =
            runTest {
                sut.setId(Uuid.randomUUID())
                sut.setCanTrackLocation(true)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertFalse(value, "Should not be able to change useLocation")
            }

        @Test
        fun `canChangeUseLocation should be true when creating transaction and able to track location data`() =
            runTest {
                sut.setCanTrackLocation(true)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertTrue(value, "Should be able to change useLocation")
            }

        @Test
        fun `canChangeUseLocation should be true when duplicating transaction and able to track location data`() =
            runTest {
                sut.setId(Uuid.randomUUID())
                savedStateHandle["duplicate"] = true
                sut.setCanTrackLocation(true)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertTrue(value, "Should be able to change useLocation")
            }
    }

    @Nested
    inner class CanChangeLocationUnitTest {
        @Nested
        inner class NewTransaction {
            @Test
            fun `canChangeLocation should be false when creating transaction, cannot track and using location data`() =
                runTest {
                    sut.setCanTrackLocation(false)
                    sut.setUseLocation(true)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be false when creating transaction, able to track and not using location data`() =
                runTest {
                    sut.setCanTrackLocation(true)
                    sut.setUseLocation(false)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be false when creating transaction, cannot track and not using location data`() =
                runTest {
                    sut.setCanTrackLocation(false)
                    sut.setUseLocation(false)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be true when creating transaction, able to track and using location data`() =
                runTest {
                    sut.setCanTrackLocation(true)
                    sut.setUseLocation(true)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertTrue(value, "canChangeLocation should be true")
                }
        }

        @Nested
        inner class DuplicationTransaction {
            @BeforeEach
            fun setup() {
                sut.setId(Uuid.randomUUID())
                savedStateHandle["duplicate"] = true
            }

            @Test

            fun `canChangeLocation should be false when duplicating transaction, cannot track and using location data`() =
                runTest {
                    sut.setCanTrackLocation(false)
                    sut.setUseLocation(true)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be false when duplicating transaction, able to track and not using location data`() =
                runTest {
                    sut.setCanTrackLocation(true)
                    sut.setUseLocation(false)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be false when duplicating transaction, cannot track and not using location data`() =
                runTest {
                    sut.setCanTrackLocation(false)
                    sut.setUseLocation(false)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be true when duplicating transaction, able to track and using location data`() =
                runTest {
                    sut.setCanTrackLocation(true)
                    sut.setUseLocation(true)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertTrue(value, "canChangeLocation should be true")
                }
        }

        @Nested
        inner class CanChangeLocationForEditingUnitTest {
            @BeforeEach
            fun setup() {
                sut.setId(Uuid.randomUUID())
            }

            @Test
            fun `canChangeLocation should be false when editing transaction, cannot track`() =
                runTest {
                    sut.setCanTrackLocation(false)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be false when editing transaction, able to track and removed location`() =
                runTest {
                    sut.setCanTrackLocation(true)
                    sut.removeLocation()

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be true when editing transaction, able track and manual location`() =
                runTest {
                    sut.setCanTrackLocation(true)
                    sut.setManualLocation(.0, .0)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertTrue(value, "canChangeLocation should be true")
                }
        }
    }

    @Nested
    inner class ResettingCurrentLocationValue {
        @Test
        fun `setUseLocation should reset location value when setting false value`() {
            savedStateHandle["location-data"] = LocationData.ManualValue(1.0, 1.0)

            sut.setUseLocation(false)

            Assertions.assertEquals(LocationData.NoLocation, savedStateHandle["location-data"])
        }

        @Test
        fun `setUseLocation should not reset location value when setting true value`() {
            savedStateHandle["location-data"] = LocationData.ManualValue(1.0, 1.0)

            sut.setUseLocation(true)

            Assertions.assertNotEquals(LocationData.NoLocation, savedStateHandle["location-data"])
            Assertions.assertEquals(
                LocationData.ManualValue(1.0, 1.0),
                savedStateHandle["location-data"]
            )
        }

        @Test
        fun `setCanTrackLocation should reset location value when setting false value`() {
            savedStateHandle["location-data"] = LocationData.ManualValue(1.0, 1.0)

            sut.setCanTrackLocation(false)

            Assertions.assertEquals(LocationData.NoLocation, savedStateHandle["location-data"])
        }

        @Test
        fun `setCanTrackLocation should not reset location value when setting true value`() {
            savedStateHandle["location-data"] = LocationData.ManualValue(1.0, 1.0)

            sut.setCanTrackLocation(true)

            Assertions.assertNotEquals(LocationData.NoLocation, savedStateHandle["location-data"])
            Assertions.assertEquals(
                LocationData.ManualValue(1.0, 1.0),
                savedStateHandle["location-data"]
            )
        }
    }

    @Nested
    inner class ScanReceipt {
        private var status: ReceiptScanStatus? = null

        @BeforeEach
        fun setup() {
            CoroutineScope(testDispatcher).launch {
                sut.receiptScanState.collect { status = it }
            }
        }

        @Test
        fun `handleReceiptInfo should set ReceiptError state for ReceiptInfo_Error`() = runTest {
            sut.handleReceiptInfo(ReceiptInfo.Error(0))

            Assertions.assertInstanceOf(ReceiptScanStatus.ReceiptError::class.java, status)
        }

        @Test
        fun `handleReceiptInfo should set date and amount`() = runTest {
            fillSplitsFromReceipt.emit(false)

            val date = LocalDateTime(2024, 1, 4, 17, 44)
            sut.handleReceiptInfo(ReceiptInfo.Success(date = date, amount = 75.3))

            Assertions.assertEquals(
                date.toString(),
                savedStateHandle["date"]
            )
            Assertions.assertEquals(BigDecimal.valueOf(75.3), savedStateHandle["amount"])
        }

        @Test
        fun `handleReceiptInfo should error for empty login`() = runTest {
            fillSplitsFromReceipt.emit(true)
            fnsLogin.emit("")
            fnsPassword.emit("1")

            sut.handleReceiptInfo(ReceiptInfo.Success())

            Assertions.assertEquals(ReceiptScanStatus.LoginDataError, status)
        }

        @Test
        fun `handleReceiptInfo should error for empty password`() = runTest {
            fillSplitsFromReceipt.emit(true)
            fnsLogin.emit("1")
            fnsPassword.emit("")

            sut.handleReceiptInfo(ReceiptInfo.Success())

            Assertions.assertEquals(ReceiptScanStatus.LoginDataError, status)
        }

        @Test
        fun `handleReceiptInfo should error for empty login and password`() = runTest {
            fillSplitsFromReceipt.emit(true)
            fnsLogin.emit("")
            fnsPassword.emit("")

            sut.handleReceiptInfo(ReceiptInfo.Success())

            Assertions.assertEquals(ReceiptScanStatus.LoginDataError, status)
        }

        @Test
        fun `handleReceiptInfo should raise SignIn error`() = runTest {
            fillSplitsFromReceipt.emit(true)
            fnsLogin.emit("1")
            fnsPassword.emit("1")
            coEvery { receiptInfoServiceMock.login("1", "1") } returns NetworkResult.Error()

            sut.handleReceiptInfo(ReceiptInfo.Success())

            Assertions.assertInstanceOf(ReceiptScanStatus.SignInError::class.java, status)
        }

        @Test
        fun `handleReceiptInfo should raise GettingTicketError error`() = runTest {
            fillSplitsFromReceipt.emit(true)
            fnsLogin.emit("1")
            fnsPassword.emit("1")
            coEvery {
                receiptInfoServiceMock.login(
                    any<String>(),
                    any<String>()
                )
            } returns NetworkResult.Success("123")
            coEvery {
                receiptInfoServiceMock.getTicket(
                    "123",
                    any<String>()
                )
            } returns NetworkResult.Error()

            sut.handleReceiptInfo(ReceiptInfo.Success())

            Assertions.assertInstanceOf(ReceiptScanStatus.GettingTicketError::class.java, status)
        }

        @Test
        fun `handleReceiptInfo should raise ReceiptNotFoundError error`() = runTest {
            fillSplitsFromReceipt.emit(true)
            fnsLogin.emit("1")
            fnsPassword.emit("1")
            coEvery {
                receiptInfoServiceMock.login(
                    any<String>(),
                    any<String>()
                )
            } returns NetworkResult.Success("123")
            coEvery {
                receiptInfoServiceMock.getTicket(
                    any<String>(),
                    any<String>()
                )
            } returns NetworkResult.Success("")

            sut.handleReceiptInfo(ReceiptInfo.Success())

            Assertions.assertEquals(ReceiptScanStatus.ReceiptNotFoundError, status)
        }

        @Test
        fun `handleReceiptInfo should raise GettingReceiptError error`() = runTest {
            fillSplitsFromReceipt.emit(true)
            fnsLogin.emit("1")
            fnsPassword.emit("1")
            coEvery {
                receiptInfoServiceMock.login(
                    any<String>(),
                    any<String>()
                )
            } returns NetworkResult.Success("123")
            coEvery {
                receiptInfoServiceMock.getTicket(
                    any<String>(),
                    any<String>()
                )
            } returns NetworkResult.Success("321")
            coEvery {
                receiptInfoServiceMock.getReceipt(
                    "123",
                    "321"
                )
            } returns NetworkResult.Error()

            sut.handleReceiptInfo(ReceiptInfo.Success())

            Assertions.assertInstanceOf(ReceiptScanStatus.GettingReceiptError::class.java, status)
        }
    }

    @Nested
    inner class EditAndExecute {
        lateinit var id: Uuid

        @BeforeEach
        fun setup() {
            id = Uuid.randomUUID()
            every {
                memoProcessorMock.processTemplates(
                    any<String>(),
                    any<LocalDateTime>()
                )
            } answers { firstArg() }
            every { scheduledTransactionDaoMock.getSplits(any<Uuid>()) } returns emptyList()
            every { currencyDaoMock.getForAccount(any<Uuid>()) } returns Currency.UNKNOWN
            every {
                splitDataModelFactoryMock.from(
                    any<ScheduledSplit>(),
                    any(),
                    any()
                )
            } answers {
                SplitDataModel(
                    thirdArg(),
                    SplitUiModel(id = Uuid.randomUUID(), amount = Amount.Unknown)
                )
            }
            every { tagDaoMock.getScheduledTags(any<Uuid>()) } returns emptyList()
        }

        @Test
        fun `should set transfer account and amount from the other transaction`() {
            val otherId = Uuid.randomUUID()
            val otherAccountId = Uuid.randomUUID()
            coEvery { scheduledTransactionDaoMock.getItem(id) } returns ScheduledTransaction(
                otherTransactionId = otherId
            )
            every { scheduledTransactionDaoMock.getOther(id) } returns ScheduledTransaction(
                amount = BigDecimal(17.4),
                accountId = otherAccountId
            )

            sut.editAndExecuteSchedule(id)

            Assertions.assertEquals(otherAccountId, savedStateHandle["other-account"])
            Assertions.assertEquals(BigDecimal(17.4), savedStateHandle["other-amount"])
        }

        @Test
        fun `should process memo with nextPayDate`() {
            val transaction = ScheduledTransaction(
                nextPayDate = LocalDateTime(2024, 5, 2, 15, 45, 12),
                memo = "foo"
            )
            coEvery { scheduledTransactionDaoMock.getItem(id) } returns transaction

            sut.editAndExecuteSchedule(id)

            verify { memoProcessorMock.processTemplates(transaction.memo, transaction.nextPayDate) }
        }

        @Test
        fun `should process splits memo with nextPayDate`() {
            val transaction = ScheduledTransaction(
                nextPayDate = LocalDateTime(2024, 5, 2, 15, 45, 12),
                memo = "foo"
            )
            coEvery { scheduledTransactionDaoMock.getItem(id) } returns transaction
            every { scheduledTransactionDaoMock.getSplits(id) } returns listOf(
                ScheduledSplit(memo = "s"),
                ScheduledSplit(memo = "s"),
                ScheduledSplit(memo = "s")
            )

            sut.editAndExecuteSchedule(id)

            verify(exactly = 3) {
                memoProcessorMock.processTemplates("s", transaction.nextPayDate)
            }
        }

        @Test
        fun `should have tags from scheduled transaction`() = runTest {
            coEvery { scheduledTransactionDaoMock.getItem(id) } returns ScheduledTransaction()
            every { tagDaoMock.getScheduledTags(id) } returns listOf("t1", "t3")

            sut.editAndExecuteSchedule(id)

            Assertions.assertArrayEquals(arrayOf("t1", "t3"), sut.tags.first().toTypedArray())
        }
    }

    @Nested
    inner class AccountIdInTransaction {
        @Test
        fun `sourceAccount should be UNKNOWN when setting invalid account`() = runTest {
            sut.accountId = Uuid.randomUUID()

            Assertions.assertEquals(Account.UNKNOWN, _sut.sourceAccount.first().first)
        }

        @Test
        fun `sourceAccount should be UNKNOWN when setting transaction with invalid account`() =
            runTest {
                every { transactionDaoMock.getFlow(any<Uuid>()) } returns flowOf(
                    Transaction(
                        accountId = Uuid.randomUUID()
                    )
                )

                sut.setId(Uuid.randomUUID())

                Assertions.assertEquals(Account.UNKNOWN, _sut.sourceAccount.first().first)
            }

        @Test
        fun `should mark changed when setting transaction with invalid account`() = runTest {
            allAccountsFlow.emit(emptyList())
            every { transactionDaoMock.getFlow(any<Uuid>()) } returns flowOf(Transaction(accountId = Uuid.randomUUID()))

            sut.setId(Uuid.randomUUID())

            Assertions.assertTrue(_sut.hasChanges.first())
        }

        @Test
        fun `should not mark changed when setting transaction with valid account`() = runTest {
            val account =
                Account(id = Uuid.randomUUID(), name = "Test account", balance = BigDecimal.ONE)
            allAccountsFlow.emit(listOf(account))
            every { transactionDaoMock.getFlow(any<Uuid>()) } returns flowOf(Transaction(accountId = account.id))

            sut.setId(Uuid.randomUUID())

            Assertions.assertFalse(_sut.hasChanges.first())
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
        sut.setId(UUID.randomUUID())
//        kotlinx.coroutines.delay(2000)

        Assertions.assertEquals(id2, _sut.account.first().id)
    }

    @Test
    fun `should use first account when account is empty`() = runTest {
        val id1 = Uuid.randomUUID()
        every { accountDaoMock.firstOpenId() } returns id1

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
        sut.setId(UUID.randomUUID())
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
        sut.setId(Uuid.randomUUID())
//        kotlinx.coroutines.delay(1000)

        Assertions.assertEquals(Account.UNKNOWN.name, _sut.account.first().name)
    }

    @Test
    fun `should use unknown account when no accounts`() = runTest {
        allAccountsFlow.emit(emptyList())
        savedStateHandle["account"] = Uuid.randomUUID()
        sut.setId(Uuid.randomUUID())
//        kotlinx.coroutines.delay(1000)

        Assertions.assertEquals(Account.UNKNOWN.name, _sut.account.first().name)
    }

    @Nested
    inner class TransactionCreation {
        @Test
        fun `should generate number when creating new transaction and generateTransactionNumberFlow=true`() = runTest {
            generateTransactionNumber.emit(true)
            every { transactionDaoMock.getLatestNumber(any<Uuid>()) } returns "foo"

            sut.setId(Uuid.randomUUID())

            Assertions.assertEquals("foo", sut.numberText.first())
        }

        @Test
        fun `should not have number when creating new transaction and generateTransactionNumberFlow=false`() = runTest {
            generateTransactionNumber.emit(false)
            every { transactionDaoMock.getLatestNumber(any<Uuid>()) } returns "foo"

            sut.setId(Uuid.randomUUID())

            Assertions.assertEquals("", sut.numberText.first())
        }
    }
}
