package ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.application

import androidx.room3.Room
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.helpers.buildFtsQuery
import ru.alexeystarchikov.moneywallet.models.Receiver
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.uuid.Uuid

/** Receiver hierarchy over a real database: full names, delete trigger and search index work together. */
class ReceiverHierarchyServiceDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )
    private val sut = ReceiverHierarchyService(database)

    @AfterTest
    fun tearDown() = database.close()

    private suspend fun add(name: String, parent: Receiver? = null) = sut.add(name, "", parent?.id)

    private suspend fun fullNames() = database.receiverDao.all().map { it.fullName }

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

        sut.update(mall.id, "Center", "", null)

        assertEquals(listOf<String?>("Center", "Center:Shop", "Center:Shop:Desk"), fullNames())
    }

    @Test
    fun moveUpdatesFullNamesOfAllDescendants() = runTest {
        val mall = add("Mall")
        val shop = add("Shop")
        add("Desk", shop)

        sut.update(shop.id, "Shop", "", mall.id)
        assertEquals(listOf<String?>("Mall", "Mall:Shop", "Mall:Shop:Desk"), fullNames())

        sut.update(shop.id, "Shop", "", null)
        assertEquals(listOf<String?>("Mall", "Shop", "Shop:Desk"), fullNames())
    }

    @Test
    fun receiverCannotBecomeChildOfItselfOrItsDescendant() = runTest {
        val mall = add("Mall")
        val shop = add("Shop", mall)
        val desk = add("Desk", shop)

        sut.update(shop.id, "Shop", "", desk.id)
        assertEquals(mall.id, database.receiverDao.get(shop.id)?.parentId)

        sut.update(shop.id, "Store", "", shop.id)
        assertEquals(mall.id, database.receiverDao.get(shop.id)?.parentId)
        assertEquals(listOf<String?>("Mall", "Mall:Store", "Mall:Store:Desk"), fullNames())
    }

    @Test
    fun deleteMovesChildrenAndTransactionsToParent() = runTest {
        val mall = add("Mall")
        val shop = add("Shop", mall)
        val desk = add("Desk", shop)
        val transaction = addTransaction(shop)

        sut.delete(shop.id)

        assertEquals(listOf<String?>("Mall", "Mall:Desk"), fullNames())
        assertEquals(mall.id, database.receiverDao.get(desk.id)?.parentId)
        assertEquals(mall.id, database.transactionDao.get(transaction)?.receiverId)
    }

    @Test
    fun deleteOfRootMakesChildrenRootsAndClearsTransactions() = runTest {
        val mall = add("Mall")
        val shop = add("Shop", mall)
        val transaction = addTransaction(mall)

        sut.delete(mall.id)

        assertEquals(listOf<String?>("Shop"), fullNames())
        assertNull(database.receiverDao.get(shop.id)?.parentId)
        assertNull(database.transactionDao.get(transaction)?.receiverId)
    }

    @Test
    fun transactionIsFoundByCurrentParentName() = runTest {
        val mall = add("Mall")
        addTransaction(add("Shop", mall))
        assertEquals(1, foundTransactions("mall"))

        sut.update(mall.id, "Center", "", null)

        assertEquals(1, foundTransactions("center"))
        assertEquals(0, foundTransactions("mall"))
    }

    @Test
    fun blankDescriptionIsStoredAsNull() = runTest {
        val added = sut.add("Mall", " ", null)
        assertNull(database.receiverDao.get(added.id)?.description)

        sut.update(added.id, "Mall", "desc", null)
        assertEquals("desc", database.receiverDao.get(added.id)?.description)

        sut.update(added.id, "Mall", " ", null)
        assertNull(database.receiverDao.get(added.id)?.description)
    }

    @Test
    fun updateKeepsUserId() = runTest {
        val userId = "user"
        val mall = Receiver(id = Uuid.random(), name = "Mall").also { it.userId = userId }
        database.receiverDao.add(mall)

        sut.update(mall.id, "Center", "", null)

        assertEquals(userId, database.receiverDao.get(mall.id)?.userId)
    }

    @Test
    fun deleteOfMissingReceiverChangesNothing() = runTest {
        add("Mall")

        assertFalse(sut.delete(Uuid.random()))

        assertEquals(listOf<String?>("Mall"), fullNames())
    }
}
