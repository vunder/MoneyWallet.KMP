package ru.alexeystarchikov.moneywallet.currencies.domain

import ru.alexeystarchikov.moneywallet.models.Currency

sealed interface CurrencyDeleteEvent {
    data object None : CurrencyDeleteEvent
    data class CouldNotDeletePrimaryCurrency(val name: String, val isoCode: String) :
        CurrencyDeleteEvent

    data class CouldNotDeleteCurrencyInUse(
        val name: String,
        val isoCode: String,
        val accounts: List<String>
    ) : CurrencyDeleteEvent

    data class CurrencyDeleteConfirmation(val currency: CurrencyModel) : CurrencyDeleteEvent
}
