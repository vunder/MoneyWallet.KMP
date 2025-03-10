package ru.alexeystarchikov.moneywallet.map

import kotlin.uuid.Uuid

data class TransactionInfo(
    val id: Uuid,
    val date:String,
    val amount: String,
    val lat:Double,
    val lon:Double
)