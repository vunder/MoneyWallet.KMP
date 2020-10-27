package ru.alexeystarchikov.moneywallet.Services.notifications

import ru.alexeystarchikov.moneywallet.eventbus.BusEvent

class SharedDataSendingNotification(active: Boolean) : SharedDataNotification(active), BusEvent
