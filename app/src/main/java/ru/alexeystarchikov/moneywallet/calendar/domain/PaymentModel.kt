package ru.alexeystarchikov.moneywallet.calendar.domain

sealed class PaymentModel {
    data object Recurrent : PaymentModel()
    data object Transfer : PaymentModel()
    data object Income : PaymentModel()
    data object Expense : PaymentModel()
    data object Unknown : PaymentModel()
}
