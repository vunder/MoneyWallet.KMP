package ru.alexeystarchikov.moneywallet.data

import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.services.TimeService
import java.util.*

class TimeServiceImpl : TimeService {
    override fun getCurrent(): Calendar = Calendar.getInstance(Locale.getDefault())

    override fun resetTime(calendar: Calendar) {
        calendar.resetTime()
    }
}
