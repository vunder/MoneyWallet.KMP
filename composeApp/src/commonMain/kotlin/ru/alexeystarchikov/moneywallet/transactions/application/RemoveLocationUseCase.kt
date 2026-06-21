package ru.alexeystarchikov.moneywallet.transactions.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import kotlin.uuid.Uuid

class RemoveLocationUseCase(
    private var database: IMoneyWalletDatabase
) {
    suspend operator fun invoke(transactionIds: List<Uuid>): Boolean {
        var hasChanged = false
        database.runInTransaction {
            for (transactionId in transactionIds) {
                if (database.transactionDao.hasLocation(transactionId)) {
                    val transaction = database.transactionDao.get(transactionId)
                    val oldTransactionNotification =
                        ModelFactory.toNotification(database, transaction)
                    database.transactionDao.removeLocation(transactionId)
                    val newTransactionNotification =
                        ModelFactory.toNotification(database, transaction)
                    GlobalBus.post(
                        TransactionNotificationPair(
                            oldTransactionNotification,
                            newTransactionNotification
                        )
                    )
                    GlobalBus.post(DataChangeNotification("TransactionLocation", null))
                    hasChanged = true
                }
            }
        }
        return hasChanged
    }
}
