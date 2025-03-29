package ru.alexeystarchikov.moneywallet.data

import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import nl.jacobras.humanreadable.HumanReadable
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.services.TimeService

class TimeServiceImpl : TimeService {
    override fun getTime(): Long = Clock.System.now().toEpochMilliseconds()
    override fun getLocalDateTime(): LocalDateTime = currentLocalDateTime()
    override fun getLocalDate(): LocalDate = currentLocalDateTime().date
    override fun timeAgo(fromDate: LocalDate): String = timeAgo(fromDate.atTime(0, 0))
    override fun timeAgo(fromDateTime: LocalDateTime): String =
        HumanReadable.timeAgo(fromDateTime.toInstant(TimeZone.currentSystemDefault()))
}
