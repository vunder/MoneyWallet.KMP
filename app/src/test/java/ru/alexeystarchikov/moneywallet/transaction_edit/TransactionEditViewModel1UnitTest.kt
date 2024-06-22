package ru.alexeystarchikov.moneywallet.transaction_edit

import android.location.Location
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.SavedStateHandle
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import java.math.BigDecimal
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionEditViewModel1UnitTest {
    private lateinit var savedStateHandle: SavedStateHandle
    private lateinit var transactionPreferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var appPreferenceAccessorMock: ApplicationPreferenceAccessor
    private lateinit var memoProcessorMock: MemoProcessor
    private lateinit var locationObserverMock: LocationObserver
    private lateinit var locationsFlow: MutableSharedFlow<Location>
    private lateinit var categoryUiModelFactoryMock: CategoryUiModelFactory
    private lateinit var accountDaoMock: AccountDao
    private lateinit var tagDaoMock: TagDao
    private lateinit var transactionDaoMock: TransactionDao
    private lateinit var currencyDaoMock: CurrencyDao
    private lateinit var splitDataModelFactoryMock: SplitDataModelFactory

    private lateinit var sut: TransactionEditViewModel1

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        savedStateHandle = SavedStateHandle()
        transactionPreferenceAccessorMock = mockk<TransactionPreferenceAccessor> {
            every { useContacts } returns true
            every { useLocationByDefault } returns true
            every { generateTransactionNumber } returns false
            every { fieldsOrderFlow } returns flowOf(emptyList())
            every { fieldsOrder } returns emptyList()
        }
        appPreferenceAccessorMock = mockk<ApplicationPreferenceAccessor> {
            every { lastUsedAccountId } returns emptyGuid()
            every { preserveDecimals } returns true
        }
        memoProcessorMock = mockk<MemoProcessor>()

        locationsFlow = MutableSharedFlow(1)
        locationObserverMock = mockk<LocationObserver> {
            every { locations } returns locationsFlow
        }

        categoryUiModelFactoryMock = mockk<CategoryUiModelFactory>()

        tagDaoMock = mockk<TagDao> {
            every { allTagsFlow } returns flowOf(emptyList())
        }
        accountDaoMock = mockk<AccountDao> {
            every { firstOpenId() } returns UUID.randomUUID()
            every { allWithCurrency() } returns flowOf(listOf(
                AccountWithCurrency().apply {
                    account = Account(balance = BigDecimal.ZERO)
                    currency = Currency(isMain = true)
                }
            ))
        }
        transactionDaoMock = mockk<TransactionDao> {
            every { getFlow(any<UUID>()) } returns flowOf(null)
        }
        currencyDaoMock = mockk<CurrencyDao> {
            every { getForAccount(any<UUID>()) } returns null
        }

        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { tagDao } returns tagDaoMock
            every { accountDao } returns accountDaoMock
            every { transactionDao } returns transactionDaoMock
            every { currencyDao } returns currencyDaoMock
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        splitDataModelFactoryMock = mockk<SplitDataModelFactory>()

        sut = TransactionEditViewModel1(
            savedStateHandle,
            databaseMock,
            transactionPreferenceAccessorMock,
            appPreferenceAccessorMock,
            memoProcessorMock,
            locationObserverMock,
            categoryUiModelFactoryMock,
            splitDataModelFactoryMock,
            mockk<SystemContactsProvider>()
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
                sut.setDuplicate(true)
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
                sut.setDuplicate(true)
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
                sut.setDuplicate(true)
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
    inner class OtherAmount {
        @Test
        fun `should set other-amount to transaction amount when changing category to transfer`() =
            runTest {
                val value = BigDecimal(45.76)
                sut.amount = value
                sut.otherAccountId = UUID.randomUUID()

                Assertions.assertEquals(
                    value,
                    savedStateHandle.get<BigDecimal>("other-amount"),
                    "should set other amount"
                )
            }

        @Test
        fun `should set other-amount to zero when setting category`() = runTest {
            sut.amount = BigDecimal(564.77)
            sut.otherAccountId = UUID.randomUUID()
            sut.categoryId = UUID.randomUUID()

            Assertions.assertEquals(
                BigDecimal.ZERO,
                savedStateHandle.get<BigDecimal>("other-amount"),
                "should reset other amount"
            )
        }
    }
}