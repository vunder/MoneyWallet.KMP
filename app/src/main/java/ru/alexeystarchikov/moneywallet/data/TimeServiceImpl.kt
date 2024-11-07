package ru.alexeystarchikov.moneywallet.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.services.TimeService
import java.util.Calendar
import java.util.Locale

class TimeServiceImpl : TimeService {
    override fun getCurrent(): Calendar = Calendar.getInstance(Locale.getDefault())

    override fun getLocalDateTime(): LocalDateTime = currentLocalDateTime()

    override fun getLocalDate(): LocalDate = currentLocalDateTime().date
}
