package ru.alexeystarchikov.moneywallet.measure

import kotlinx.serialization.Serializable

@Serializable
internal data class EventRequest(
    val events: List<Event>,
    val spans: List<Event> = emptyList()
)
