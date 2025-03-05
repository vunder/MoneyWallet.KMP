package ru.alexeystarchikov.moneywallet.currencies.domain

sealed interface RateUpdateEvent {
    data object None : RateUpdateEvent
    data object GettingValue : RateUpdateEvent
    data class Error(val message: String) : RateUpdateEvent
    data class NotFound(val isoCode: String) : RateUpdateEvent
    data class Updated(val updatedCount: Int = 1) : RateUpdateEvent
}
