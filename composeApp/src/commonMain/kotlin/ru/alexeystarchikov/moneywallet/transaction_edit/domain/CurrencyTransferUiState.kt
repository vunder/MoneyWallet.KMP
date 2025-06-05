package ru.alexeystarchikov.moneywallet.transaction_edit.domain

data class CurrencyTransferUiState(
    val sourceCurrencyTitle: String,
    val destCurrencyTitle: String,
    val currencyCode: String,
    val exchangeCurrencyCode: String,
) {
    companion object {
        val EMPTY = CurrencyTransferUiState("", "", "", "")
    }
}