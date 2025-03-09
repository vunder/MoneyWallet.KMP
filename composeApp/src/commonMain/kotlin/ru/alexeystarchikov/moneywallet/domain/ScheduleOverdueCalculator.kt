package ru.alexeystarchikov.moneywallet.domain

import kotlinx.datetime.LocalDate

interface ScheduleOverdueCalculator {
    operator fun invoke(today: LocalDate, atDate: LocalDate): ScheduleOverdue
}