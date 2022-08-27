package ru.alexeystarchikov.moneywallet.models.worklog

enum class LaunchType(val value: Int) {
    Unknown(0), Manual(1), Periodical(2), Auto(3);
}
