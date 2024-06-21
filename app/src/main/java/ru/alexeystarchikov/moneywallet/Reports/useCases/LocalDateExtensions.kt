package ru.alexeystarchikov.moneywallet.Reports.useCases

import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Date

fun LocalDate.toDateWithoutTime(): Date =
    Date.from(
        this.atStartOfDay().atZone(ZoneOffset.systemDefault()).toInstant()
    )

fun LocalDate.toDateAtEndOfDay(): Date =
    Date.from(
        this.atStartOfDay().plusDays(1).minusNanos(1).atZone(ZoneOffset.systemDefault()).toInstant()
    )
