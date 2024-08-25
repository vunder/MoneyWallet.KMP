package ru.alexeystarchikov.moneywallet.domain

import java.time.LocalDate

interface ScheduleOverdueCalculator {
    operator fun invoke(today: LocalDate, atDate: LocalDate): ScheduleOverdue
}