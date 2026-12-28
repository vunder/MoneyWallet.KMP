package ru.alexeystarchikov.moneywallet.viewModels

import androidx.room3.Room
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.application.ReceiverHierarchyService
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.models.Receiver
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

/** Receiver list and search over a real database. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReceiversViewModelDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )
    private lateinit var sut: ReceiversViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        sut = ReceiversViewModel(
            database,
            ReceiverHierarchyService(database),
            mock { every { activateReceiverSearchFlow } returns flowOf(false) },
            mock(MockMode.autofill),
            mock(MockMode.autofill)
        )
    }

    @AfterTest
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    private suspend fun add(name: String, parent: Receiver? = null): Receiver {
        lateinit var result: Receiver
        sut.add(name, "", parent?.id) { result = it }.join()
        return result
    }

    private suspend fun listed() = sut.uiState.first().receivers
        .map { it as ReceiverUiModel.SimpleReceiverUiModel }
        .map { it.name to it.level }

    @Test
    fun listShowsChildrenRightAfterTheirParent() = runTest {
        val mall = add("Mall")
        add("Mall 2")
        add("Desk", add("Shop", mall))

        assertEquals(listOf("Mall" to 0, "Shop" to 1, "Desk" to 2, "Mall 2" to 0), listed())
    }

    @Test
    fun childrenOfSameNamedReceiversAreNotMixed() = runTest {
        add("Desk", add("Shop"))
        add("Till", add("Shop"))

        val list = sut.uiState.first().receivers.map { it as ReceiverUiModel.SimpleReceiverUiModel }

        assertEquals(listOf(0, 1, 0, 1), list.map { it.level })
        assertEquals(list[0].id, list[1].parentId)
        assertEquals(list[2].id, list[3].parentId)
    }

    @Test
    fun receiverWithMissingParentIsListedAsRoot() = runTest {
        database.receiverDao.add(Receiver(id = Uuid.random(), name = "Lost", parentId = Uuid.random()))

        assertEquals(listOf("Lost" to 0), listed())
    }

    @Test
    fun searchKeepsParentsOfMatches() = runTest {
        val mall = add("Mall")
        add("Shop", mall)
        add("Cafe", mall)
        add("Other")

        sut.setQuery("sho")

        assertEquals(listOf("Mall" to 0, "Shop" to 1), listed())
    }

    @Test
    fun wrongAndMissingFullNamesAreReported() = runTest {
        val mall = add("Mall")
        val shop = add("Shop", mall)
        assertEquals(emptyList(), database.receiverDao.getReceiversWithIncorrectFullName())

        database.receiverDao.update(Receiver(id = mall.id, name = "Mall"))
        database.receiverDao.update(Receiver(id = shop.id, name = "Shop", fullName = "Old:Shop", description = "d", parentId = mall.id))

        val fixed = database.receiverDao.getReceiversWithIncorrectFullName()
        assertEquals(setOf<String?>("Mall", "Mall:Shop"), fixed.map { it.fullName }.toSet())
        assertEquals("d", fixed.single { it.id == shop.id }.description)
        assertEquals(mall.id, fixed.single { it.id == shop.id }.parentId)
    }
}
