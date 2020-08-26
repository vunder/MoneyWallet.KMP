package ru.alexeystarchikov.moneywallet.Services.Notifications

import ru.alexeystarchikov.moneywallet.eventbus.BusEvent

class SharedDataReceivingNotification(active: Boolean) : SharedDataNotification(active), BusEvent