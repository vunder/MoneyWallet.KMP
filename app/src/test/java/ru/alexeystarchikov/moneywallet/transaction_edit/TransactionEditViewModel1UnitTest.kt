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
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionEditViewModel1UnitTest {
    private lateinit var savedStateHandle: SavedStateHandle
    private lateinit var transactionPreferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var appPreferenceAccessorMock: ApplicationPreferenceAccessor
    private lateinit var memoProcessorMock: MemoProcessor
    private lateinit var locationObserverMock: LocationObserver
    private lateinit var categoryUiModelFactoryMock: CategoryUiModelFactory
    private lateinit var tagDaoMock: TagDao
    private lateinit var sut: TransactionEditViewModel1

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        savedStateHandle = SavedStateHandle()
        transactionPreferenceAccessorMock = mockk<TransactionPreferenceAccessor>() {
            every { useContacts } returns true
        }
        appPreferenceAccessorMock = mockk<ApplicationPreferenceAccessor>()
        memoProcessorMock = mockk<MemoProcessor>()
        locationObserverMock = mockk<LocationObserver>()
        categoryUiModelFactoryMock = mockk<CategoryUiModelFactory>()

        tagDaoMock = mockk<TagDao> {
            every { allTagsFlow } returns flowOf(emptyList())
        }

        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { tagDao } returns tagDaoMock
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        sut = TransactionEditViewModel1(
            savedStateHandle,
            databaseMock,
            transactionPreferenceAccessorMock,
            appPreferenceAccessorMock,
            memoProcessorMock,
            locationObserverMock,
            categoryUiModelFactoryMock
        )
    }

    @Test
    fun foo() {
        //
    }
}