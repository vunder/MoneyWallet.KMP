package ru.alexeystarchikov.moneywallet.viewModels

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito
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
        val dbMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        daoMock = Mockito.mock(ReceiverDao::class.java)
        Mockito.`when`(daoMock.all).thenReturn(flowOf(emptyList()))
        Mockito.`when`(daoMock.getAll(Mockito.anyString())).thenReturn(flowOf(emptyList()))
        Mockito.`when`(dbMock.receiverDao).thenReturn(daoMock)

        preferenceAccessorMock = Mockito.mock(TransactionPreferenceAccessor::class.java)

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
        Mockito.verify(daoMock, Mockito.only()).all
        Mockito.verifyNoMoreInteractions(daoMock)
    }

    @Test
    fun shouldReturnFilteredEntities() {
        runBlocking {
            sut.setQuery("foo")
            sut.receivers.firstOrNull()
        }
        Mockito.verify(daoMock, Mockito.never()).all
        Mockito.verify(daoMock, Mockito.only()).getAll("foo")
        Mockito.verifyNoMoreInteractions(daoMock)
    }

    @Test
    fun shouldReturnAllEntitiesAfterSettingEmptyFilter() {
        runBlocking {
            sut.setQuery("foo")
            sut.setQuery("")
            sut.receivers.firstOrNull()
        }
        Mockito.verify(daoMock, Mockito.only()).all
        Mockito.verifyNoMoreInteractions(daoMock)
    }
}
