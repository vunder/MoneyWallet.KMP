package ru.alexeystarchikov.moneywallet.application

interface ScreenLogger {
    fun pageStart(pageName: String, pageClass: String)
    fun pageEnd(pageName: String)
}
