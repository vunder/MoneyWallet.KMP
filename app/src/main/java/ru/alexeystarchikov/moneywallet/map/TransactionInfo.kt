package ru.alexeystarchikov.moneywallet.map

import com.benasher44.uuid.Uuid
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionLocation

data class TransactionInfo(
    val id: Uuid,
    val date:String,
    val amount: String,
    val lat:Double,
    val lon:Double
)