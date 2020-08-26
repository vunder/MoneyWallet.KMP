package ru.alexeystarchikov.moneywallet.Services.Notifications;

import ru.alexeystarchikov.moneywallet.eventbus.BusEvent;

public class SharedDataReceivingNotification extends SharedDataNotification implements BusEvent {
    public SharedDataReceivingNotification(boolean active) {
        super(active);
    }
}
