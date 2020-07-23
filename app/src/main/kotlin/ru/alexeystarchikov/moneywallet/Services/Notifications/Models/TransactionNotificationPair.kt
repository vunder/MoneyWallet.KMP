package ru.alexeystarchikov.moneywallet.Services.Notifications.Models

import android.util.Pair

class TransactionNotificationPair
/**
 * Constructor for a Pair.
 *
 * @param first  the first object in the Pair
 * @param second the second object in the pair
 */
(first: TransactionNotification?, second: TransactionNotification?) : Pair<TransactionNotification?, TransactionNotification?>(first, second) {
    constructor(first: TransactionNotification?, second: TransactionNotification?, fromSync: Boolean) : this(first, second) {
        if (first != null) {
            first.FromSync = fromSync
        }
        if (second != null) {
            second.FromSync = fromSync
        }
    }
}