package ru.alexeystarchikov.moneywallet.viewModels

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import io.mockk.verifyAll
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ReceiverDao
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor

class ReceiversViewModelUnitTest {
    private lateinit var daoMock: ReceiverDao
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var locationObserver: LocationObserver
    private lateinit var sut: ReceiversViewModel

    @BeforeEach
    fun prepare() {
        daoMock = mockk<ReceiverDao> {
            every { all } returns flowOf(emptyList())
            every { getAll(any<String>()) } returns flowOf(emptyList())
        }
        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { receiverDao } returns daoMock
        }

        preferenceAccessorMock = mockk<TransactionPreferenceAccessor>()

        locationObserver = mockk<LocationObserver>()
        every { locationObserver.locations } returns flowOf(null)
        every { locationObserver setProperty "checkLastKnowLocation" value any<Boolean>() } just runs

        sut = ReceiversViewModel(MoneyWalletDatabase(dbMock), preferenceAccessorMock, locationObserver)
    }

    @Test
    fun shouldReturnAllEntitiesOnFirstQuery() {
        runBlocking {
            sut.receivers.firstOrNull()
        }

        verifyAll { daoMock.all }
    }

    @Test
    fun shouldReturnFilteredEntities() {
        runBlocking {
            sut.setQuery("foo")
            sut.receivers.firstOrNull()
        }

        verify(exactly = 0) { daoMock.all }
        verifyAll { daoMock.getAll("foo") }
    }

    @Test
    fun shouldReturnAllEntitiesAfterSettingEmptyFilter() {
        runBlocking {
            sut.setQuery("foo")
            sut.setQuery("")
            sut.receivers.firstOrNull()
        }

        verifyAll { daoMock.all }
    }
}
