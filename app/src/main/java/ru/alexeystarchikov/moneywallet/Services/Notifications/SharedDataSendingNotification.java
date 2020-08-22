package ru.alexeystarchikov.moneywallet.Services.Notifications;

import ru.alexeystarchikov.moneywallet.eventbus.BusEvent;

public class SharedDataSendingNotification extends SharedDataNotification implements BusEvent {
    public SharedDataSendingNotification(boolean active) {
        super(active);
    }
}
