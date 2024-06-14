package ru.alexeystarchikov.moneywallet.transaction_edit.domain

sealed interface RefreshRateState {
    data object None : RefreshRateState
    data object Refreshing : RefreshRateState
    data class Error(val error: String) : RefreshRateState
    data class NoRate(val message: String) : RefreshRateState
    data object Done : RefreshRateState
}