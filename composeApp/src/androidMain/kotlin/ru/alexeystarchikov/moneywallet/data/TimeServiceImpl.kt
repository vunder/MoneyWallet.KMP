package ru.alexeystarchikov.moneywallet.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.services.TimeService

class TimeServiceImpl : TimeService {
    override fun getLocalDateTime(): LocalDateTime = currentLocalDateTime()

    override fun getLocalDate(): LocalDate = currentLocalDateTime().date
}
