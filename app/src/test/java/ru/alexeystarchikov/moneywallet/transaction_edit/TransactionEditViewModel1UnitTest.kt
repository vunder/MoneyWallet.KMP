package ru.alexeystarchikov.moneywallet.transaction_edit

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.SavedStateHandle
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import org.junit.Rule
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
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
    private lateinit var categoryUiModelFactoryMock: CategoryUiModelFactory
    private lateinit var accountDaoMock: AccountDao
    private lateinit var tagDaoMock: TagDao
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
        }
        appPreferenceAccessorMock = mockk<ApplicationPreferenceAccessor> {
            every { lastUsedAccountId } returns emptyGuid()
            every { preserveDecimals } returns true
        }
        memoProcessorMock = mockk<MemoProcessor>()

        locationObserverMock = mockk<LocationObserver> {
            every { locations } returns flowOf()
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

        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { tagDao } returns tagDaoMock
            every { accountDao } returns accountDaoMock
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
            splitDataModelFactoryMock
        )
    }

    @Test
    fun foo() {
        //
    }
}