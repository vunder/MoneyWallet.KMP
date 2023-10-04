package ru.alexeystarchikov.moneywallet.Reports.useCases

import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

fun LocalDate.toStartDate(): Date =
    Date.from(
        this.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
    )

fun LocalDate.toEndDate(): Date =
    Date.from(
        this.plusDays(1).atStartOfDay().minusNanos(1).atZone(ZoneId.systemDefault()).toInstant()
    )
