package ru.alexeystarchikov.moneywallet.transaction_edit

import android.location.Location
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo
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
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.UUID

class TransactionEditViewModelUnitTest : TransactionEditViewModelBaseUnitTest() {
    private lateinit var locationObserverMock: LocationObserver
    private lateinit var locationsFlow: MutableSharedFlow<Location>
    private lateinit var receiptInfoServiceMock: ReceiptInfoService
    private lateinit var memoProcessorMock: MemoProcessor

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
                sut.setId(UUID.randomUUID())
                sut.setCanTrackLocation(false)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertFalse(value, "Should not be able to change useLocation")
            }

        @Test
        fun `canChangeUseLocation should be false when duplicating transaction and cannot track location data`() =
            runTest {
                sut.setId(UUID.randomUUID())
                savedStateHandle["duplicate"] = true
                sut.setCanTrackLocation(false)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertFalse(value, "Should not be able to change useLocation")
            }

        @Test
        fun `canChangeUseLocation should be false when editing transaction and able to track location data`() =
            runTest {
                sut.setId(UUID.randomUUID())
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
                sut.setId(UUID.randomUUID())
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
                sut.setId(UUID.randomUUID())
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
                sut.setId(UUID.randomUUID())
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
            every { transactionPreferenceAccessorMock.fillSplitsFromReceipt } returns false

            val date = Calendar.getInstance().apply { set(2024, 1, 4, 17, 44) }.time
            sut.handleReceiptInfo(ReceiptInfo.Success(date = date, amount = 75.3))

            Assertions.assertEquals(
                date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime(),
                savedStateHandle["date"]
            )
            Assertions.assertEquals(BigDecimal.valueOf(75.3), savedStateHandle["amount"])
        }

        @Test
        fun `handleReceiptInfo should error for empty login`() = runTest {
            every { transactionPreferenceAccessorMock.fillSplitsFromReceipt } returns true
            every { transactionPreferenceAccessorMock.fnsLogin } returns ""
            every { transactionPreferenceAccessorMock.fnsPassword } returns "1"

            sut.handleReceiptInfo(ReceiptInfo.Success())

            Assertions.assertEquals(ReceiptScanStatus.LoginDataError, status)
        }

        @Test
        fun `handleReceiptInfo should error for empty password`() = runTest {
            every { transactionPreferenceAccessorMock.fillSplitsFromReceipt } returns true
            every { transactionPreferenceAccessorMock.fnsLogin } returns "1"
            every { transactionPreferenceAccessorMock.fnsPassword } returns ""

            sut.handleReceiptInfo(ReceiptInfo.Success())

            Assertions.assertEquals(ReceiptScanStatus.LoginDataError, status)
        }

        @Test
        fun `handleReceiptInfo should error for empty login and password`() = runTest {
            every { transactionPreferenceAccessorMock.fillSplitsFromReceipt } returns true
            every { transactionPreferenceAccessorMock.fnsLogin } returns ""
            every { transactionPreferenceAccessorMock.fnsPassword } returns ""

            sut.handleReceiptInfo(ReceiptInfo.Success())

            Assertions.assertEquals(ReceiptScanStatus.LoginDataError, status)
        }

        @Test
        fun `handleReceiptInfo should raise SignIn error`() = runTest {
            every { transactionPreferenceAccessorMock.fillSplitsFromReceipt } returns true
            every { transactionPreferenceAccessorMock.fnsLogin } returns "1"
            every { transactionPreferenceAccessorMock.fnsPassword } returns "1"
            coEvery { receiptInfoServiceMock.login("1", "1") } returns NetworkResult.Error()

            sut.handleReceiptInfo(ReceiptInfo.Success())

            Assertions.assertInstanceOf(ReceiptScanStatus.SignInError::class.java, status)
        }

        @Test
        fun `handleReceiptInfo should raise GettingTicketError error`() = runTest {
            every { transactionPreferenceAccessorMock.fillSplitsFromReceipt } returns true
            every { transactionPreferenceAccessorMock.fnsLogin } returns "1"
            every { transactionPreferenceAccessorMock.fnsPassword } returns "1"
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
            every { transactionPreferenceAccessorMock.fillSplitsFromReceipt } returns true
            every { transactionPreferenceAccessorMock.fnsLogin } returns "1"
            every { transactionPreferenceAccessorMock.fnsPassword } returns "1"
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
            every { transactionPreferenceAccessorMock.fillSplitsFromReceipt } returns true
            every { transactionPreferenceAccessorMock.fnsLogin } returns "1"
            every { transactionPreferenceAccessorMock.fnsPassword } returns "1"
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
        @BeforeEach
        fun setup() {
            every {
                memoProcessorMock.processTemplates(
                    any<String>(),
                    any<Date>()
                )
            } answers { firstArg() }
            every { scheduledTransactionDaoMock.getSplits(any<UUID>()) } returns emptyList()
            every { currencyDaoMock.getForAccount(any<UUID>()) } returns Currency.UNKNOWN
            every {
                splitDataModelFactoryMock.from(
                    any<ScheduledSplit>(),
                    any(),
                    any()
                )
            } answers {
                SplitDataModel(
                    thirdArg(),
                    SplitUiModel(id = UUID.randomUUID(), amount = Amount.Unknown)
                )
            }
        }

        @Test
        fun `should set transfer account and amount from the other transaction`() {
            val id = UUID.randomUUID()
            val otherId = UUID.randomUUID()
            val otherAccountId = UUID.randomUUID()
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
            val id = UUID.randomUUID()
            val transaction = ScheduledTransaction(
                nextPayDate = Calendar.getInstance().apply { set(2024, 5, 2, 15, 45, 12) }.time,
                memo = "foo"
            )
            coEvery { scheduledTransactionDaoMock.getItem(id) } returns transaction

            sut.editAndExecuteSchedule(id)

            verify { memoProcessorMock.processTemplates(transaction.memo, transaction.nextPayDate) }
        }

        @Test
        fun `should process splits memo with nextPayDate`() {
            val id = UUID.randomUUID()
            val transaction = ScheduledTransaction(
                nextPayDate = Calendar.getInstance().apply { set(2024, 5, 2, 15, 45, 12) }.time,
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
    }

    @Nested
    inner class AccountIdInTransaction {
        @Test
        fun `sourceAccount should be UNKNOWN when setting invalid account`() = runTest {
            sut.accountId = UUID.randomUUID()

            Assertions.assertEquals(Account.UNKNOWN, _sut.sourceAccount.first().first)
        }

        @Test
        fun `sourceAccount should be UNKNOWN when setting transaction with invalid account`() =
            runTest {
                every { transactionDaoMock.getFlow(any<UUID>()) } returns flowOf(
                    Transaction(
                        accountId = UUID.randomUUID()
                    )
                )

                sut.setId(UUID.randomUUID())

                Assertions.assertEquals(Account.UNKNOWN, _sut.sourceAccount.first().first)
            }

        @Test
        fun `should mark changed when setting transaction with invalid account`() = runTest {
            allAccountsFlow.emit(emptyList())
            every { transactionDaoMock.getFlow(any<UUID>()) } returns flowOf(Transaction(accountId = UUID.randomUUID()))

            sut.setId(UUID.randomUUID())

            Assertions.assertTrue(_sut.hasChanges.first())
        }

        @Test
        fun `should not mark changed when setting transaction with valid account`() = runTest {
            val account =
                Account(id = UUID.randomUUID(), name = "Test account", balance = BigDecimal.ONE)
            allAccountsFlow.emit(listOf(account))
            every { transactionDaoMock.getFlow(any<UUID>()) } returns flowOf(Transaction(accountId = account.id))

            sut.setId(UUID.randomUUID())

            Assertions.assertFalse(_sut.hasChanges.first())
        }
    }
}