package ru.alexeystarchikov.moneywallet.viewModels

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import io.mockk.verifyAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ReceiverDao
import ru.alexeystarchikov.moneywallet.domain.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReceiversViewModelUnitTest {
    private lateinit var daoMock: ReceiverDao
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var locationObserver: LocationObserver
    private lateinit var sut: ReceiversViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        daoMock = mockk<ReceiverDao> {
            every { all } returns flowOf(emptyList())
            every { getAll(any<String>()) } returns flowOf(emptyList())
        }
        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { receiverDao } returns daoMock
        }

        preferenceAccessorMock = mockk<TransactionPreferenceAccessor> {
            every { activateReceiverSearchFlow } returns flowOf(false)
        }

        locationObserver = mockk<LocationObserver>()
        every { locationObserver.locations } returns flowOf(null)
        every { locationObserver setProperty "checkLastKnowLocation" value any<Boolean>() } just runs

        sut = ReceiversViewModel(
            MoneyWalletDatabase(dbMock),
            preferenceAccessorMock,
            locationObserver
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun shouldReturnAllEntitiesOnFirstQuery() = runTest {
        sut.receivers.firstOrNull()

        verifyAll { daoMock.all }
    }

    @Test
    fun shouldReturnFilteredEntities() = runTest {
        sut.setQuery("foo")
        sut.receivers.firstOrNull()

        verify(exactly = 0) { daoMock.all }
        verifyAll { daoMock.getAll("foo") }
    }

    @Test
    fun shouldReturnAllEntitiesAfterSettingEmptyFilter() = runTest {
        sut.setQuery("foo")
        sut.setQuery("")
        sut.receivers.firstOrNull()

        verifyAll { daoMock.all }
    }
}
