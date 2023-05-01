package ru.alexeystarchikov.moneywallet.map

import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionLocation

data class TransactionInfo(
    val transaction: Transaction,
    val currency: Currency,
    val location: TransactionLocation
)