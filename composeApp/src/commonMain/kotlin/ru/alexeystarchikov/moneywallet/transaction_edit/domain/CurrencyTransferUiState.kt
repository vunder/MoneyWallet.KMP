package ru.alexeystarchikov.moneywallet.transaction_edit.domain

data class CurrencyTransferUiState(
    val sourceCurrencyTitle: String,
    val destCurrencyTitle: String,
    val currencyCode: String,
    val exchangeCurrencyCode: String,

    val sourceAmountText: String,

    val exchangeRateText: String,
    val exchangeRateError: Boolean,
    val amountText: String,
    val amountError: Boolean,

    val refreshRateState: RefreshRateState
) {
    companion object {
        val EMPTY = CurrencyTransferUiState(
            "",
            "",
            "",
            "",
            "",
            "",
            false,
            "",
            false,
            RefreshRateState.None
        )
    }
}