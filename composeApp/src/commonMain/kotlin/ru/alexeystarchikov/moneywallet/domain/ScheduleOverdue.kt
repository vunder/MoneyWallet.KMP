package ru.alexeystarchikov.moneywallet.domain

sealed class ScheduleOverdue {
    /**
     * More than two days overdue
     */
    data class Overdue(val days: Int) : ScheduleOverdue()
    data object TheDayBeforeYesterday : ScheduleOverdue()
    data object Yesterday : ScheduleOverdue()
    data object Today : ScheduleOverdue()
    data object Tomorrow : ScheduleOverdue()
    data object TheDayAfterTomorrow : ScheduleOverdue()
    data class Later(val days: Int) : ScheduleOverdue()
}
