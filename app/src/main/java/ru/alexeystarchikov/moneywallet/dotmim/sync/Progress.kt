package ru.alexeystarchikov.moneywallet.dotmim.sync

interface Progress<T> {
    fun report(value: T)
}
