package ru.alexeystarchikov.moneywallet.calendar.domain

import androidx.compose.runtime.Immutable

@Immutable
data class PaymentCollection(val items: List<PaymentModel>)
