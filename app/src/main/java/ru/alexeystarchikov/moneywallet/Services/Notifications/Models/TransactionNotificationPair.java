package ru.alexeystarchikov.moneywallet.Services.Notifications.Models;

import android.util.Pair;

public class TransactionNotificationPair extends Pair<TransactionNotification, TransactionNotification> {
    /**
     * Constructor for a Pair.
     *
     * @param first  the first object in the Pair
     * @param second the second object in the pair
     */
    public TransactionNotificationPair(TransactionNotification first, TransactionNotification second) {
        super(first, second);
    }

    public TransactionNotificationPair(TransactionNotification first, TransactionNotification second, boolean fromSync) {
        this(first, second);
        if (first != null) {
            first.FromSync = fromSync;
        }
        if (second != null) {
            second.FromSync = fromSync;
        }
    }
}
