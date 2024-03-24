package ru.alexeystarchikov.moneywallet.application

interface AppTracer {
    fun event(name: String)
    fun event(name: String, properties: Map<String, String>)
}
