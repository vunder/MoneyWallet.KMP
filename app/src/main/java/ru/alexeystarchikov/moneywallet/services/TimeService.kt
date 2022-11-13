package ru.alexeystarchikov.moneywallet.services

import java.util.*

interface TimeService {
    /**
     * Gets current time as Calendar instance
     */
    fun getCurrent(): Calendar

    /**
     * Reset time value to 00:00
     * Date remain the same
     */
    fun resetTime(calendar: Calendar)
}
