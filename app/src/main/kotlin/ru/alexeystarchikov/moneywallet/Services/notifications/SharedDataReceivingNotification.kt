package ru.alexeystarchikov.moneywallet.Services.notifications

import ru.alexeystarchikov.moneywallet.eventbus.BusEvent

class SharedDataReceivingNotification(active: Boolean) : SharedDataNotification(active), BusEvent
