package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import kotlinx.serialization.Serializable

@Serializable
sealed interface TransactionEditRoutes {
    @Serializable
    data class TransactionLocation(
        val latitude: Double? = null,
        val longitude: Double? = null,
        val isTemporary: Boolean = true
    ) : TransactionEditRoutes
}
