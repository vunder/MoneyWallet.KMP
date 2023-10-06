package ru.alexeystarchikov.moneywallet.Reports.useCases

import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

fun LocalDate.toDateWithoutTime(): Date =
    Date.from(
        this.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()
    )
