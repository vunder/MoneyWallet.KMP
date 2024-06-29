package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Split

interface SplitDataModelFactory {
    fun from(entity: Split, currency: Currency): SplitDataModel
    fun from(entity: Split, currency: Currency, withState: SplitState): SplitDataModel
}