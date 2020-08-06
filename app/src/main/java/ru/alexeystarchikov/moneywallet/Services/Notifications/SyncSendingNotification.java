package ru.alexeystarchikov.moneywallet.Services.Notifications;

import ru.alexeystarchikov.moneywallet.eventbus.BusEvent;

public class SyncSendingNotification extends SyncNotification implements BusEvent {
    public SyncSendingNotification(boolean active) {
        super(active);
    }
}
