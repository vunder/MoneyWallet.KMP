package ru.alexeystarchikov.moneywallet.synchronization

fun Throwable.getCauseException(maxLevel: Int = 20): Throwable {
    var exception = this
    var level = 0
    while (level++ < maxLevel && exception.cause != null)
        exception = exception.cause!!
    return exception
}