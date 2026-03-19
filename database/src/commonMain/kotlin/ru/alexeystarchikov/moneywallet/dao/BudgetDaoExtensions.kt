package ru.alexeystarchikov.moneywallet.dao

import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.HistoryBudget
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetAccount
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetCategory
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetProject
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetReceiver
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetTag
import kotlin.uuid.Uuid

suspend fun BudgetDao.saveBudgetCreated(budget: Budget) {
    val historyEntity = HistoryBudget.budgetCreated(budget)
    addBudgetHistory(historyEntity)
    saveBudgetDependencies(budget, historyEntity)
}

suspend fun BudgetDao.saveBudgetUpdated(budget: Budget) {
    val historyEntity = HistoryBudget.budgetUpdated(budget)
    addBudgetHistory(historyEntity)
    saveBudgetDependencies(budget, historyEntity)
}

suspend fun BudgetDao.saveBudgetDeleted(budget: Budget) {
    val historyEntity = HistoryBudget.budgetDeleted(budget)
    addBudgetHistory(historyEntity)
    saveBudgetDependencies(budget, historyEntity)
}

private suspend fun BudgetDao.saveBudgetDependencies(budget: Budget, historyEntity: HistoryBudget) {
    getAccounts(budget.id).forEach { account ->
        addBudgetAccountHistory(
            HistoryBudgetAccount(
                Uuid.new(),
                historyEntity.id,
                account.id
            )
        )
    }
    getCategories(budget.id).forEach { category ->
        addBudgetCategoryHistory(
            HistoryBudgetCategory(
                Uuid.new(),
                historyEntity.id,
                category.id
            )
        )
    }
    getProjects(budget.id).forEach { project ->
        addBudgetProjectHistory(
            HistoryBudgetProject(
                Uuid.new(),
                historyEntity.id,
                project.id
            )
        )
    }
    if (hasNullProject(budget.id)) {
        addBudgetProjectHistory(
            HistoryBudgetProject(
                Uuid.new(),
                historyEntity.id,
                null
            )
        )
    }
    getReceivers(budget.id).forEach { receiver ->
        addBudgetReceiverHistory(
            HistoryBudgetReceiver(
                Uuid.new(),
                historyEntity.id,
                receiver.id
            )
        )
    }
    if (hasNullReceiver(budget.id)) {
        addBudgetReceiverHistory(
            HistoryBudgetReceiver(
                Uuid.new(),
                historyEntity.id,
                null
            )
        )
    }
    getTagIds(budget.id).forEach { tagId ->
        addBudgetTagHistory(
            HistoryBudgetTag(
                Uuid.new(),
                historyEntity.id,
                tagId
            )
        )
    }
}
