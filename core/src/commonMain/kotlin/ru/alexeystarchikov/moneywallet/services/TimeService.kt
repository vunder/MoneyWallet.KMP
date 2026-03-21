package ru.alexeystarchikov.moneywallet.services

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

interface TimeService {
    fun getTime(): Long
    fun getLocalDateTime(): LocalDateTime
    fun getLocalDate(): LocalDate
    fun timeAgo(fromDate: LocalDate): String
    fun timeAgo(fromDateTime: LocalDateTime): String
}
