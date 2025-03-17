package ru.alexeystarchikov.moneywallet.viewModels

import io.mockk.coEvery
import io.mockk.coVerify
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
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Receiver
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class ReceiversViewModelUnitTest {
    private lateinit var daoMock: ReceiverDao
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var locationObserver: LocationObserver
    private lateinit var sut: ReceiversViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        daoMock = mockk(relaxed = true)
        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { receiverDao } returns daoMock
        }

        preferenceAccessorMock = mockk(relaxed = true)

        locationObserver = mockk()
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

    @Test
    fun `update should call dao without description when description is empty`() = runTest {
        sut.update(Uuid.random(), "name", "").join()

        coVerify { daoMock.update(match { it.name == "name" && it.description == null }) }
    }

    @Test
    fun `update should call dao without description when description is blank`() = runTest {
        sut.update(Uuid.random(), "name", "").join()

        coVerify { daoMock.update(match { it.name == "name" && it.description == null }) }
    }

    @Test
    fun `update should call dao`() = runTest {
        sut.update(Uuid.random(), "name", "foo").join()

        coVerify { daoMock.update(match { it.name == "name" && it.description == "foo" }) }
    }

    @Test
    fun `delete not should call dao delete when no db entity`() = runTest {
        coEvery { daoMock.get(any<Uuid>()) } returns null

        sut.delete(ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "name")).join()

        coVerify(exactly = 0) { daoMock.delete(any<Receiver>()) }
    }

    @Test
    fun `delete should call dao delete with db entity`() = runTest {
        val dbEntity = Receiver()
        coEvery { daoMock.get(any<Uuid>()) } returns dbEntity

        sut.delete(ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "name")).join()

        coVerify { daoMock.delete(dbEntity) }
    }
}
