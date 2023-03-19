package ru.alexeystarchikov.moneywallet.dataImport

data class ImportStatistics(
    val accounts: Int,
    val transactions: Int,
    val splits: Int,
    var transfers: Int
) {
    fun anyChange() = (accounts + transactions + splits + transfers) > 0
}
