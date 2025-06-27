package ru.alexeystarchikov.moneywallet.reports.models

interface IPercentageChange {
    val changeText: String
    val isPositive: Boolean
}