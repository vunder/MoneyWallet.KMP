package ru.alexeystarchikov.moneywallet.reports.models

interface IPercentageChange {
    val amountChangeText: String
    val percentageChangeText: String
    val isPositive: Boolean
}