package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import ru.alexeystarchikov.moneywallet.models.Split

interface SplitDataModelFactory {
    fun from(entity: Split): SplitDataModel
    fun from(entity: Split, withState: SplitState): SplitDataModel
}