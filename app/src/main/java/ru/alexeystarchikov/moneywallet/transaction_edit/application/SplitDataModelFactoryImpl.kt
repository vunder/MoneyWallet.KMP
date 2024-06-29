package ru.alexeystarchikov.moneywallet.transaction_edit.application

import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.ProjectUiModel
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitUiModel

class SplitDataModelFactoryImpl(
    private val database: MoneyWalletDatabase,
    private val categoryUiModelFactory: CategoryUiModelFactory
): SplitDataModelFactory {
    override fun from(entity: Split, currency: Currency): SplitDataModel = from(entity, currency, SplitState.NoChanges)
    override fun from(entity: Split, currency: Currency, withState: SplitState): SplitDataModel {
        val c =
            if (entity.categoryId != null) database.categoryDao[entity.categoryId] else null
        val p =
            if (entity.projectId != null) database.projectDao[entity.projectId] else null
        return SplitDataModel(
            state = withState,
            item = SplitUiModel(
                id = entity.id,
                category = categoryUiModelFactory.from(c),
                project = if (p != null)
                    ProjectUiModel(p.id, p.fullName ?: p.name)
                else
                    null,
                amount = Amount.ExpenseAmount(currency.amountToText(entity.amount), entity.amount),
                memo = entity.memo ?: ""
            )
        )
    }
}