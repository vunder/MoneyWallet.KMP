package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.Split

interface SplitDataModelFactory {
    suspend fun from(
        entity: ScheduledSplit,
        currency: Currency,
        preserveDecimals: Boolean,
        withState: SplitState
    ): SplitDataModel

    suspend fun from(
        entity: Split,
        currency: Currency,
        preserveDecimals: Boolean,
        withState: SplitState
    ): SplitDataModel
}
