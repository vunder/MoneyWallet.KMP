package ru.alexeystarchikov.moneywallet.transaction_edit.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.ProjectUiModel
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitUiModel
import kotlin.uuid.Uuid

class SplitDataModelFactoryImpl(
    private val database: IMoneyWalletDatabase,
    private val categoryUiModelFactory: CategoryUiModelFactory,
    private val platform: Platform
) : SplitDataModelFactory {
    override suspend fun from(
        entity: ScheduledSplit,
        currency: Currency,
        preserveDecimals: Boolean,
        withState: SplitState
    ): SplitDataModel {
        val c =
            if (entity.categoryId != null) database.categoryDao.getFlow(entity.categoryId)
                .first() else null
        val p =
            if (entity.projectId != null) database.projectDao.get(entity.projectId) else null
        return create(
            id = entity.id,
            category = c,
            project = p,
            amount = entity.amount,
            amountText = entity.amount.formatWith(platform, currency, preserveDecimals),
            memo = entity.memo ?: "",
            state = withState
        )
    }

    override suspend fun from(
        entity: Split,
        currency: Currency,
        preserveDecimals: Boolean,
        withState: SplitState
    ): SplitDataModel {
        val c =
            if (entity.categoryId != null)
                database.categoryDao.getFlow(entity.categoryId).first()
            else
                null
        val p =
            if (entity.projectId != null)
                database.projectDao.get(entity.projectId)
            else
                null
        return create(
            id = entity.id,
            category = c,
            project = p,
            amount = entity.amount,
            amountText = entity.amount.formatWith(platform, currency, preserveDecimals),
            memo = entity.memo ?: "",
            state = withState
        )
    }

    private fun create(
        id: Uuid,
        category: Category?,
        project: Project?,
        amount: BigDecimal,
        amountText: String,
        memo: String,
        state: SplitState
    ) =
        SplitDataModel(
            state = state,
            item = SplitUiModel(
                id = id,
                category = categoryUiModelFactory.from(category),
                project = if (project != null)
                    ProjectUiModel(project.id, project.fullName ?: project.name)
                else
                    null,
                amount = Amount.ExpenseAmount(amountText, amount),
                memo = memo
            )
        )
}
