package ru.alexeystarchikov.moneywallet.services.notifications.models

import ru.alexeystarchikov.moneywallet.eventbus.BusEvent

class DataChangeNotification(
    val dataTable: String,
    val model: Any?
) : BusEvent
