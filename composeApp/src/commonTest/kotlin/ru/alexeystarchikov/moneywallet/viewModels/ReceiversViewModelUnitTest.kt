package ru.alexeystarchikov.moneywallet.viewModels

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matching
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ReceiverDao
import ru.alexeystarchikov.moneywallet.domain.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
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

        daoMock = mock {
            every { all } returns flowOf()
            every { getAll(any()) } returns flowOf()
            everySuspend { update(any()) } returns Unit
            everySuspend { delete(any()) } returns Unit
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { receiverDao } returns daoMock
        }

        preferenceAccessorMock = mock(MockMode.autofill)

        locationObserver = mock {
            every { locations } returns flowOf(null)
            every { checkLastKnowLocation } returns false
            every { checkLastKnowLocation = true } returns Unit
        }

        sut = ReceiversViewModel(
            databaseMock,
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

        verify { daoMock.all }
    }

    @Test
    fun shouldReturnFilteredEntities() = runTest {
        sut.setQuery("foo")
        sut.receivers.firstOrNull()

        verify(VerifyMode.exactly(0)) { daoMock.all }
        verify { daoMock.getAll("foo") }
    }

    @Test
    fun shouldReturnAllEntitiesAfterSettingEmptyFilter() = runTest {
        sut.setQuery("foo")
        sut.setQuery("")
        sut.receivers.firstOrNull()

        verify { daoMock.all }
    }

    @Test
    fun `update should call dao without description when description is empty`() = runTest {
        sut.update(Uuid.random(), "name", "").join()

        verifySuspend { daoMock.update(matching { it.name == "name" && it.description == null }) }
    }

    @Test
    fun `update should call dao without description when description is blank`() = runTest {
        sut.update(Uuid.random(), "name", "").join()

        verifySuspend { daoMock.update(matching { it.name == "name" && it.description == null }) }
    }

    @Test
    fun `update should call dao`() = runTest {
        sut.update(Uuid.random(), "name", "foo").join()

        verifySuspend { daoMock.update(matching { it.name == "name" && it.description == "foo" }) }
    }

    @Test
    fun `delete not should call dao delete when no db entity`() = runTest {
        everySuspend { daoMock.get(any<Uuid>()) } returns null

        sut.delete(ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "name")).join()

        verifySuspend(VerifyMode.exactly(0)) { daoMock.delete(any<Receiver>()) }
    }

    @Test
    fun `delete should call dao delete with db entity`() = runTest {
        val dbEntity = Receiver()
        everySuspend { daoMock.get(any<Uuid>()) } returns dbEntity

        sut.delete(ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "name")).join()

        verifySuspend { daoMock.delete(dbEntity) }
    }

    @Test
    fun `add should call Dao with entity that has identifier`() = runTest {
        everySuspend { daoMock.add(any()) } returns Unit

        sut.add("name", "desc") {}.join()

        verifySuspend { daoMock.add(matching { it.name == "name" && it.description == "desc" && it.id.isNotEmpty() }) }
    }
}
