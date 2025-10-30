package ru.alexeystarchikov.moneywallet.main_screen.domain

interface AppRate {
    suspend fun monitor()
    suspend fun shouldShowRateDialog(): Boolean
}