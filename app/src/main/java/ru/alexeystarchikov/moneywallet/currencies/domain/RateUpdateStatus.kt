package ru.alexeystarchikov.moneywallet.currencies.domain

sealed class RateUpdateStatus {
    data object None : RateUpdateStatus()
    data object Updating : RateUpdateStatus()
    data object Updated : RateUpdateStatus()
    data object RateUpdateError : RateUpdateStatus()
    data object RateNotFoundError : RateUpdateStatus()
}
