package ru.alexeystarchikov.moneywallet.domain

interface TraceSpan : AutoCloseable {
    fun startNew(name: String): TraceSpan
    fun checkpoint(name: String)
    fun end(ok: Boolean)

    fun setAttribute(key: String, value: String)
}
