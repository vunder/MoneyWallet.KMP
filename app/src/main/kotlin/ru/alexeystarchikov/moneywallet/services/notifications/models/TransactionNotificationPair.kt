package ru.alexeystarchikov.moneywallet.services.notifications.models

import android.util.Pair
import ru.alexeystarchikov.moneywallet.eventbus.BusEvent

class TransactionNotificationPair
/**
 * Constructor for a Pair.
 *
 * @param first  the first object in the Pair
 * @param second the second object in the pair
 */
(first: TransactionNotification?, second: TransactionNotification?) : Pair<TransactionNotification?, TransactionNotification?>(first, second), BusEvent {
    constructor(first: TransactionNotification?, second: TransactionNotification?, fromSync: Boolean) : this(first, second) {
        if (first != null) {
            first.FromSync = fromSync
        }
        if (second != null) {
            second.FromSync = fromSync
        }
    }
}
