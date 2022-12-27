package ru.alexeystarchikov.moneywallet.services.notifications

import ru.alexeystarchikov.moneywallet.eventbus.Queue
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair

/**
 * Queues of events based on subjects. Keep in mind that they all are hot and if you need just
 * one event use smth like .take(1) to finish stream.
 */
object EventQueue {
    val SHARED_DATA_SEND_EVENT: Queue<SharedDataSendingNotification> = Queue.of(
        SharedDataSendingNotification::class.java
    ).defaultEvent(SharedDataSendingNotification(false)).replay().get()
    val SHARED_DATA_RECEIVE_EVENT: Queue<SharedDataReceivingNotification> = Queue.of(
        SharedDataReceivingNotification::class.java
    ).defaultEvent(SharedDataReceivingNotification(false)).replay().get()
    val TRANSACTION_NOTIFICATION_EVENT: Queue<TransactionNotificationPair> = Queue.of(
        TransactionNotificationPair::class.java
    ).get()
    val DATA_CHANGE_NOTIFICATION_EVENT: Queue<DataChangeNotification> = Queue.of(DataChangeNotification::class.java).get()
    val SYNC_NOTIFICATION_EVENT: Queue<SyncNotification> = Queue.of(SyncNotification::class.java).get()
}
