package ru.alexeystarchikov.moneywallet.services

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import java.util.*

interface TimeService {
    /**
     * Gets current time as Calendar instance
     */
    fun getCurrent(): Calendar

    fun getLocalDateTime(): LocalDateTime
    fun getLocalDate(): LocalDate
}
