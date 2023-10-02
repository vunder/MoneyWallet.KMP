package ru.alexeystarchikov.moneywallet.calendar.domain

import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.models.Transaction

sealed class PaymentModel {
    data class Recurrent(val item: ScheduledTransactionDetails) : PaymentModel()
    data class Transfer(var item: Transaction) : PaymentModel()
    data class Income(var item: Transaction) : PaymentModel()
    data class Expense(var item: Transaction) : PaymentModel()
    data object Unknown : PaymentModel()
}
