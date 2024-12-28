package ru.alexeystarchikov.moneywallet.preferences.transactions.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class RemoveLocationUseCase(
    private var database: MoneyWalletDatabase
) {
    operator fun invoke(transactionIds: List<Uuid>): Boolean {
        var hasChanged = false
        for (transactionId in transactionIds) {
            if (database.transactionDao.hasLocation(transactionId)) {
                val transaction = database.transactionDao[transactionId]
                val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
                database.transactionDao.removeLocation(transactionId)
                val newTransactionNotification = ModelFactory.toNotification(database, transaction)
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
        return hasChanged
    }
}
