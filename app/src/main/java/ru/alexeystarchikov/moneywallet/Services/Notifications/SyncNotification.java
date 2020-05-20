package ru.alexeystarchikov.moneywallet.Services.Notifications;

public class SyncNotification {
    SyncNotification(boolean active) {
        this.active = active;
    }

    public boolean active;
}
