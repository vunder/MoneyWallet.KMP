package ru.alexeystarchikov.moneywallet.transactions.domain

import ru.alexeystarchikov.moneywallet.transactions.application.ChangeCategoryUseCase
import ru.alexeystarchikov.moneywallet.transactions.application.ChangeProjectUseCase
import ru.alexeystarchikov.moneywallet.transactions.application.ChangeReceiverUseCase
import ru.alexeystarchikov.moneywallet.transactions.application.ChangeTagsUseCase
import ru.alexeystarchikov.moneywallet.transactions.application.ConfirmTransactionsUseCase
import ru.alexeystarchikov.moneywallet.transactions.application.DeleteTransactionsUseCase
import ru.alexeystarchikov.moneywallet.transactions.application.RemoveLocationUseCase

interface TransactionsUseCasesFactory {
    fun getConfirmTransactionsUseCase(): ConfirmTransactionsUseCase
    fun getDeleteTransactionsUseCase(): DeleteTransactionsUseCase
    fun getChangeCategoryUseCase(): ChangeCategoryUseCase
    fun getChangeProjectUseCase(): ChangeProjectUseCase
    fun getChangeReceiverUseCase(): ChangeReceiverUseCase
    fun getRemoveLocationUseCase(): RemoveLocationUseCase
    fun getChangeTagsUseCase(): ChangeTagsUseCase
}
