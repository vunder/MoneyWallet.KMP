package ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.application

import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Receiver
import kotlin.uuid.Uuid

/** Changes receivers and keeps their hierarchy consistent: no cycles, full names match the parents */
class ReceiverHierarchyService(
    private val database: IMoneyWalletDatabase
) {
    suspend fun add(name: String, description: String, parentId: Uuid?): Receiver {
        val receiver = Receiver(Uuid.new(), name, parentId?.let { database.receiverDao.get(it) }, description.ifBlank { null })
        database.receiverDao.add(receiver)
        return receiver
    }

    /** A parent that would make a cycle is ignored, the receiver stays where it is */
    suspend fun update(id: Uuid, name: String, description: String, parentId: Uuid?): Receiver {
        lateinit var receiver: Receiver
        database.runInTransaction {
            val source = database.receiverDao.get(id)
            val newParentId = if (isInBranch(parentId, id)) source?.parentId else parentId
            receiver = Receiver(id, name, newParentId?.let { database.receiverDao.get(it) }, description.ifBlank { null })
            receiver.userId = source?.userId
            database.receiverDao.update(receiver)
            if (source?.fullName != receiver.fullName)
                updateChildren(id, receiver)
        }
        return receiver
    }

    /** Moves children and transactions to the parent. Returns false when there is no such receiver */
    suspend fun delete(id: Uuid): Boolean {
        val entity = database.receiverDao.get(id) ?: return false
        database.runInTransaction {
            updateChildren(entity.id, entity.parentId?.let { database.receiverDao.get(it) })
            // Transactions are moved to the parent by the delete_receiver trigger
            database.receiverDao.delete(entity)
        }
        return true
    }

    /** Attaches children of [receiverId] to [parent] and recalculates full names of the whole branch */
    private suspend fun updateChildren(receiverId: Uuid, parent: Receiver?) {
        for (child in database.receiverDao.getChildren(receiverId)) {
            child.moveTo(parent)
            database.receiverDao.update(child)
            updateChildren(child.id, child)
        }
    }

    /** Whether [receiverId] is [branchId] or one of its descendants */
    private suspend fun isInBranch(receiverId: Uuid?, branchId: Uuid): Boolean {
        val visited = mutableSetOf<Uuid>()
        var current = receiverId
        while (current != null && visited.add(current)) {
            if (current == branchId) return true
            current = database.receiverDao.get(current)?.parentId
        }
        return false
    }
}
