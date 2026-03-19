package ru.alexeystarchikov.moneywallet.models.worklog

enum class Status(val value: Int) {
    Unknown(0), Success(1), Failure(2);
}
