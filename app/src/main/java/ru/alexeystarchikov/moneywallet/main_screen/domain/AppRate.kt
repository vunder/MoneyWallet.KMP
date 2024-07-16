package ru.alexeystarchikov.moneywallet.main_screen.domain

interface AppRate {
    fun monitor()
    fun shouldShowRateDialog(): Boolean
}