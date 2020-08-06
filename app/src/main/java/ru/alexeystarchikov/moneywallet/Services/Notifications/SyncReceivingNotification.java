package ru.alexeystarchikov.moneywallet.Services.Notifications;

import ru.alexeystarchikov.moneywallet.eventbus.BusEvent;

public class SyncReceivingNotification extends SyncNotification implements BusEvent {
    public SyncReceivingNotification(boolean active) {
        super(active);
    }
}
