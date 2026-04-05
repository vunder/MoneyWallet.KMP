package ru.alexeystarchikov.moneywallet.map.domain

import androidx.compose.runtime.Stable
import kotlin.uuid.Uuid

@Stable
data class TransactionInfo(
    val id: Uuid,
    val date: String,
    val amount: String,
    val lat: Double,
    val lon: Double
)
