package ru.alexeystarchikov.moneywallet.projection.domain

sealed class Period(val count: Int) {
    class Months(count: Int) : Period(count)
    class Years(count: Int) : Period(count)
}