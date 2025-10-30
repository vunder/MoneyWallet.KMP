package ru.alexeystarchikov.moneywallet.domain

enum class ScheduleOverdue {
    /**
     * More than two days overdue
     */
    Overdue,
    TheDayBeforeYesterday,
    Yesterday,
    Today,
    Tomorrow,
    TheDayAfterTomorrow,
    Later
}