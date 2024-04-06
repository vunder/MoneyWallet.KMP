package ru.alexeystarchikov.moneywallet.preferences.transactions.application

import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.preferences.transactions.domain.TransactionsUseCasesFactory
import javax.inject.Inject

class TransactionsUseCasesImpl @Inject constructor(
    private val database: MoneyWalletDatabase
) : TransactionsUseCasesFactory {
    override fun getConfirmTransactionsUseCase() = ConfirmTransactionsUseCase(database)

    override fun getDeleteTransactionsUseCase() = DeleteTransactionsUseCase(database)

    override fun getChangeCategoryUseCase() = ChangeCategoryUseCase(database)

    override fun getChangeProjectUseCase() = ChangeProjectUseCase(database)

    override fun getChangeReceiverUseCase() = ChangeReceiverUseCase(database)

    override fun getRemoveLocationUseCase() = RemoveLocationUseCase(database)

    override fun getChangeTagsUseCase() = ChangeTagsUseCase(database)
}
