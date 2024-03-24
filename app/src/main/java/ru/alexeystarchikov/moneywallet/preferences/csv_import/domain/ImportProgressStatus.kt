package ru.alexeystarchikov.moneywallet.preferences.csv_import.domain

enum class ImportProgressStatus {
    None,
    ImportingAccounts,
    ImportingTransactions,
    ImportingTransfers,
}
