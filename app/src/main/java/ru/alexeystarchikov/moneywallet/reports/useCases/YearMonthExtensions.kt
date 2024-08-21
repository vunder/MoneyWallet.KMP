package ru.alexeystarchikov.moneywallet.reports.useCases

import java.time.YearMonth

/**
 * Return month to which need to align
 */
fun YearMonth.backToMonth(month: Int): YearMonth =
    if (monthValue == month)
        this
    else if (monthValue > month)
        this.withMonth(month)
    else
        this.withMonth(month).minusYears(1)
