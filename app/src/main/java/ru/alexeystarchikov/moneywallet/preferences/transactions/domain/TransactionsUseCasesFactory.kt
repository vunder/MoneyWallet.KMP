package ru.alexeystarchikov.moneywallet.preferences.transactions.domain

import ru.alexeystarchikov.moneywallet.preferences.transactions.application.ChangeCategoryUseCase
import ru.alexeystarchikov.moneywallet.preferences.transactions.application.ChangeProjectUseCase
import ru.alexeystarchikov.moneywallet.preferences.transactions.application.ChangeReceiverUseCase
import ru.alexeystarchikov.moneywallet.preferences.transactions.application.ChangeTagsUseCase
import ru.alexeystarchikov.moneywallet.preferences.transactions.application.RemoveLocationUseCase

interface TransactionsUseCasesFactory {
    fun getChangeCategoryUseCase(): ChangeCategoryUseCase
    fun getChangeProjectUseCase(): ChangeProjectUseCase
    fun getChangeReceiverUseCase(): ChangeReceiverUseCase
    fun getRemoveLocationUseCase(): RemoveLocationUseCase
    fun getChangeTagsUseCase(): ChangeTagsUseCase
}
