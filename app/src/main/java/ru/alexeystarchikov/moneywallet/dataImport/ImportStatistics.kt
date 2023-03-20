package ru.alexeystarchikov.moneywallet.dataImport

import kotlin.time.Duration

data class ImportStatistics(
    val accounts: Int,
    val transactions: Int,
    val splits: Int,
    val transfers: Int,
    var duration: Duration = Duration.ZERO
) {
    fun anyChange() = (accounts + transactions + splits + transfers) > 0
}
