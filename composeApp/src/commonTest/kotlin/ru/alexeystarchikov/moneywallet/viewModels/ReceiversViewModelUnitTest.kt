package ru.alexeystarchikov.moneywallet.viewModels

import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.application.ReceiverHierarchyService
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ReceiverDao
import ru.alexeystarchikov.moneywallet.dao.pojo.ReceiverWithLevel
import ru.alexeystarchikov.moneywallet.domain.Location
import ru.alexeystarchikov.moneywallet.domain.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.ReceiverWithLocation
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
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
            every { getStructured() } returns flowOf(emptyList())
            every { getAll(any()) } returns flowOf(emptyList())
            everySuspend { get(any<Uuid>()) } returns null
            everySuspend { getChildren(any()) } returns emptyList()
            everySuspend { update(any()) } returns Unit
            everySuspend { delete(any()) } returns Unit
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { receiverDao } returns daoMock
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) -> body() }
        }

        preferenceAccessorMock = mock {
            every { activateReceiverSearchFlow } returns flowOf(false)
        }

        locationObserver = mock {
            every { locations } returns flowOf(null)
            every { checkLastKnowLocation } returns false
            every { checkLastKnowLocation = true } returns Unit
        }

        sut = ReceiversViewModel(
            databaseMock,
            ReceiverHierarchyService(databaseMock),
            preferenceAccessorMock,
            locationObserver,
            mock<CrashLogger>()
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun shouldReturnAllEntitiesOnFirstQuery() = runTest {
        sut.uiState.firstOrNull()

        verify { daoMock.getStructured() }
    }

    @Test
    fun shouldReturnFilteredEntities() = runTest {
        sut.setQuery("foo")
        sut.uiState.firstOrNull()

        verify { daoMock.getAll("foo*") }
    }

    @Test
    fun shouldReturnAllEntitiesAfterSettingEmptyFilter() = runTest {
        sut.setQuery("foo")
        sut.setQuery("")
        sut.uiState.firstOrNull()

        verify { daoMock.getStructured() }
    }

    @Test
    fun `update should call dao without description when description is empty`() = runTest {
        sut.update(Uuid.random(), "name", "", null).join()

        verifySuspend { daoMock.update(matches { it.name == "name" && it.description == null }) }
    }

    @Test
    fun `update should call dao without description when description is blank`() = runTest {
        sut.update(Uuid.random(), "name", "", null).join()

        verifySuspend { daoMock.update(matches { it.name == "name" && it.description == null }) }
    }

    @Test
    fun `update should call dao`() = runTest {
        sut.update(Uuid.random(), "name", "foo", null).join()

        verifySuspend { daoMock.update(matches { it.name == "name" && it.description == "foo" }) }
    }

    @Test
    fun `delete not should call dao delete when no db entity`() = runTest {
        everySuspend { daoMock.get(any<Uuid>()) } returns null

        sut.delete(ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "name")).join()

        verifySuspend(VerifyMode.not) { daoMock.delete(any()) }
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

        verifySuspend { daoMock.add(matches { it.name == "name" && it.description == "desc" && it.id.isNotEmpty() }) }
    }

    @Test
    fun `uiState should have empty closestReceivers when search query is not empty`() = runTest {
        everySuspend { daoMock.getAll(any()) } returns flowOf(listOf(Receiver("")))
        everySuspend { daoMock.getReceivers(any()) } returns listOf(ReceiverWithLocation())
        every { locationObserver.locations } returns flowOf(Location(0.0, 0.0, 0.0, 0.0, 0.0, ""))
        sut.setUseLocation(true)
        sut.setQuery("foo")

        val result = sut.uiState.first()

        assertEquals(0, result.closestReceivers.size)
    }

    @Test
    fun `uiState should have closestReceivers when search query is empty`() = runTest {
        everySuspend { daoMock.getAll(any()) } returns flowOf(listOf(Receiver("")))
        everySuspend { daoMock.getReceivers(any()) } returns listOf(ReceiverWithLocation())
        every { locationObserver.locations } returns flowOf(Location(0.0, 0.0, 0.0, 0.0, 0.0, ""))
        sut.setUseLocation(true)
        sut.setQuery("")

        val result = sut.uiState.first()

        assertEquals(1, result.closestReceivers.size)
    }

    @Test
    fun `uiState should have closestReceivers when search query is blank`() = runTest {
        everySuspend { daoMock.getAll(any()) } returns flowOf(listOf(Receiver("")))
        everySuspend { daoMock.getReceivers(any()) } returns listOf(ReceiverWithLocation())
        every { locationObserver.locations } returns flowOf(Location(0.0, 0.0, 0.0, 0.0, 0.0, ""))
        sut.setUseLocation(true)
        sut.setQuery("  ")

        val result = sut.uiState.first()

        assertEquals(1, result.closestReceivers.size)
    }

    @Test
    fun `uiState should have closestReceivers in meters within 1200 meters`() = runTest {
        everySuspend { daoMock.getReceivers(any()) } returns listOf(ReceiverWithLocation(name = "near", latitude = 0.0, longitude = 0.01))
        every { locationObserver.locations } returns flowOf(Location(0.0, 0.0, null, 0.0, null, ""))
        sut.setUseLocation(true)

        val result = sut.uiState.first()

        val receiver = result.closestReceivers.single()
        assertTrue(receiver is ReceiverUiModel.MDistancedReceiverUiModel)
    }

    @Test
    fun `uiState should have closestReceivers in kilometers beyond 1200 meters`() = runTest {
        everySuspend { daoMock.getReceivers(any()) } returns listOf(ReceiverWithLocation(name = "far", latitude = 0.0, longitude = 0.1))
        every { locationObserver.locations } returns flowOf(Location(0.0, 0.0, null, 0.0, null, ""))
        sut.setUseLocation(true)

        val result = sut.uiState.first()

        val receiver = result.closestReceivers.single()
        assertTrue(receiver is ReceiverUiModel.KmDistancedReceiverUiModel)
    }

    @Test
    fun `uiState should have empty closestReceivers when location usage is disabled`() = runTest {
        everySuspend { daoMock.getReceivers(any()) } returns listOf(ReceiverWithLocation())
        every { locationObserver.locations } returns flowOf(Location(0.0, 0.0, null, 0.0, null, ""))
        sut.setUseLocation(false)

        val result = sut.uiState.first()

        assertEquals(0, result.closestReceivers.size)
    }

    @Test
    fun `uiState should map receivers to simple models`() = runTest {
        val id = Uuid.random()
        every { daoMock.getStructured() } returns flowOf(listOf(ReceiverWithLevel(level = 0, name = "foo").apply { this.id = id }))

        val result = sut.uiState.first()

        assertEquals(id, result.receivers.single().id)
    }

    @Test
    fun `add should call onAdded with created receiver`() = runTest {
        everySuspend { daoMock.add(any()) } returns Unit
        var added: Receiver? = null

        sut.add("name", "desc") { added = it }.join()

        assertEquals("name", added?.name)
    }
}
