package ru.alexeystarchikov.moneywallet.Services.Notifications

import ru.alexeystarchikov.moneywallet.eventbus.BusEvent

class SharedDataSendingNotification(active: Boolean) : SharedDataNotification(active), BusEvent