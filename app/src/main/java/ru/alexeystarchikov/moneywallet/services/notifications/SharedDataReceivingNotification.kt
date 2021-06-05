package ru.alexeystarchikov.moneywallet.services.notifications

import ru.alexeystarchikov.moneywallet.eventbus.BusEvent

class SharedDataReceivingNotification(active: Boolean) : SharedDataNotification(active), BusEvent
