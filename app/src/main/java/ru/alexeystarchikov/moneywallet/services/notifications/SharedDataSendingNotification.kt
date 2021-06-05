package ru.alexeystarchikov.moneywallet.services.notifications

import ru.alexeystarchikov.moneywallet.eventbus.BusEvent

class SharedDataSendingNotification(active: Boolean) : SharedDataNotification(active), BusEvent
