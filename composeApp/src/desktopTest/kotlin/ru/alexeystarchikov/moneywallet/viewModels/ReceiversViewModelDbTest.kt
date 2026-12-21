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
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.helpers.buildFtsQuery
import ru.alexeystarchikov.moneywallet.models.Receiver
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

/** Receiver hierarchy over a real database: full names, delete trigger and search index work together. */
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

    private suspend fun fullNames() = database.receiverDao.all().map { it.fullName }

    private suspend fun listed() = sut.uiState.first().receivers
        .map { it as ReceiverUiModel.SimpleReceiverUiModel }
        .map { it.name to it.level }

    private suspend fun ReceiversViewModel.delete(receiver: Receiver) =
        delete(ReceiverUiModel.SimpleReceiverUiModel(receiver.id, receiver.name)).join()

    private suspend fun addTransaction(receiver: Receiver): Uuid {
        val id = Uuid.random()
        val account = database.accountDao.all().first().id
        database.statement(
            "INSERT INTO `Transaction` (TransactionID, Date, Amount, AccountAccountID, ReceiverReceiverID, IsConfirmed) " +
                "VALUES(?, '2026-01-01 10:00:00', -1, ?, ?, 1)"
        ) {
            bindBlob(1, id.toByteArray())
            bindBlob(2, account.toByteArray())
            bindBlob(3, receiver.id.toByteArray())
            step()
        }
        return id
    }

    private suspend fun foundTransactions(text: String): Int {
        var count = 0
        database.statement("SELECT COUNT(*) FROM TransactionFts WHERE TransactionFts MATCH ?") {
            bindText(1, buildFtsQuery(text)!!)
            step()
            count = getInt(0)
        }
        return count
    }

    @Test
    fun childGetsFullNameWithParent() = runTest {
        val mall = add("Mall")
        val shop = add("Shop", mall)
        add("Desk", shop)

        assertEquals(listOf<String?>("Mall", "Mall:Shop", "Mall:Shop:Desk"), fullNames())
    }

    @Test
    fun renameUpdatesFullNamesOfAllDescendants() = runTest {
        val mall = add("Mall")
        add("Desk", add("Shop", mall))

        sut.update(mall.id, "Center", "", null).join()

        assertEquals(listOf<String?>("Center", "Center:Shop", "Center:Shop:Desk"), fullNames())
    }

    @Test
    fun moveUpdatesFullNamesOfAllDescendants() = runTest {
        val mall = add("Mall")
        val shop = add("Shop")
        add("Desk", shop)

        sut.update(shop.id, "Shop", "", mall.id).join()
        assertEquals(listOf<String?>("Mall", "Mall:Shop", "Mall:Shop:Desk"), fullNames())

        sut.update(shop.id, "Shop", "", null).join()
        assertEquals(listOf<String?>("Mall", "Shop", "Shop:Desk"), fullNames())
    }

    @Test
    fun receiverCannotBecomeChildOfItselfOrItsDescendant() = runTest {
        val mall = add("Mall")
        val shop = add("Shop", mall)
        val desk = add("Desk", shop)

        sut.update(shop.id, "Shop", "", desk.id).join()
        assertEquals(mall.id, database.receiverDao.get(shop.id)?.parentId)

        sut.update(shop.id, "Store", "", shop.id).join()
        assertEquals(mall.id, database.receiverDao.get(shop.id)?.parentId)
        assertEquals(listOf<String?>("Mall", "Mall:Store", "Mall:Store:Desk"), fullNames())
    }

    @Test
    fun deleteMovesChildrenAndTransactionsToParent() = runTest {
        val mall = add("Mall")
        val shop = add("Shop", mall)
        val desk = add("Desk", shop)
        val transaction = addTransaction(shop)

        sut.delete(shop)

        assertEquals(listOf<String?>("Mall", "Mall:Desk"), fullNames())
        assertEquals(mall.id, database.receiverDao.get(desk.id)?.parentId)
        assertEquals(mall.id, database.transactionDao.get(transaction)?.receiverId)
    }

    @Test
    fun deleteOfRootMakesChildrenRootsAndClearsTransactions() = runTest {
        val mall = add("Mall")
        val shop = add("Shop", mall)
        val transaction = addTransaction(mall)

        sut.delete(mall)

        assertEquals(listOf<String?>("Shop"), fullNames())
        assertNull(database.receiverDao.get(shop.id)?.parentId)
        assertNull(database.transactionDao.get(transaction)?.receiverId)
    }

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
    fun transactionIsFoundByCurrentParentName() = runTest {
        val mall = add("Mall")
        addTransaction(add("Shop", mall))
        assertEquals(1, foundTransactions("mall"))

        sut.update(mall.id, "Center", "", null).join()

        assertEquals(1, foundTransactions("center"))
        assertEquals(0, foundTransactions("mall"))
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
