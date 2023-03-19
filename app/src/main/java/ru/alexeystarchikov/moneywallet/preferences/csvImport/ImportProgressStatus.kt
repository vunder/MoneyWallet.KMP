package ru.alexeystarchikov.moneywallet.preferences.csvImport

enum class ImportProgressStatus {
    None,
    ImportingAccounts,
    ImportingTransactions,
    ImportingSplits,
    ImportingTransfers,
}
