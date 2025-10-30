package ru.alexeystarchikov.moneywallet.domain

interface BackupBackgroundJob {
    fun cancelAllSingle()
    fun cancelPeriodically()
    fun launchOnce(authHeader: String)
    fun launchOnce(filename: String, authHeader: String)
    fun launchPeriodically(daysPeriod: Int)
}