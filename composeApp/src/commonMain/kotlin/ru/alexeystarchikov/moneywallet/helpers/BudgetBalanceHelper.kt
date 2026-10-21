package ru.alexeystarchikov.moneywallet.helpers

import androidx.room3.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import kotlin.uuid.Uuid

object BudgetBalanceHelper {
    suspend fun getBudgetBalance(
        budget: Budget,
        db: IMoneyWalletDatabase,
        date: LocalDateTime
    ): BigDecimal {
        val helper = BudgetTypeHelper(budget, date)
        return getBudgetBalance(budget.id, db, helper.dateStart, helper.dateEnd)
    }

    /** Budget without categories (allowed for one-time budgets) counts all expense categories */
    internal fun categoriesFilter(categories: List<Category>): String =
        if (categories.isEmpty())
            "SELECT CategoryID FROM Category WHERE IsIncome=0"
        else
            categories.joinToString(",") { "unhex('${it.id.toHexString()}')" }

    suspend fun getBudgetBalance(
        budgetId: Uuid,
        db: IMoneyWalletDatabase,
        startDate: LocalDateTime,
        endDate: LocalDateTime
    ): BigDecimal {
        val budgetAccounts = db.budgetDao.getAccounts(budgetId)
        val budgetCategories = db.budgetDao.getCategories(budgetId)
        val budgetProjects = db.budgetDao.getProjects(budgetId)
        val hasNullProject = db.budgetDao.hasNullProject(budgetId)
        val budgetReceivers = db.budgetDao.getReceivers(budgetId)
        val hasNullReceiver = db.budgetDao.hasNullReceiver(budgetId)
        val budgetTags = db.budgetDao.getTagIds(budgetId)

        //Summing transactions
        var queryBuilder =
            StringBuilder("SELECT TOTAL(`Transaction`.Amount * ($currencyRateStatement)) FROM `Transaction` JOIN Account ON (`Transaction`.AccountAccountID=Account.AccountID)")
        queryBuilder.append(" WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Account.ConsiderBalance=1)")
        if (budgetAccounts.isNotEmpty()) {
            queryBuilder
                .append(" AND (`Transaction`.AccountAccountID IN (")
                .append(budgetAccounts.joinToString(",") { "unhex('${it.id.toHexString()}')" })
                .append("))")
        }
        queryBuilder
            .append(" AND (`Transaction`.CategoryCategoryID IN (")
            .append(categoriesFilter(budgetCategories))
            .append("))")
        if (budgetProjects.isNotEmpty()) {
            queryBuilder.append(" AND (")
            if (budgetProjects.isNotEmpty()) {
                queryBuilder
                    .append("(`Transaction`.ProjectProjectID IN (")
                    .append(budgetProjects.joinToString(",") { "unhex('${it.id.toHexString()}')" })
                    .append("))")
            }
            if (hasNullProject) {
                if (budgetProjects.isNotEmpty())
                    queryBuilder.append(" OR ")
                queryBuilder.append("(`Transaction`.ProjectProjectID IS NULL)")
            }
            queryBuilder.append(")")
        }
        if (budgetReceivers.isNotEmpty()) {
            queryBuilder.append(" AND (")
            if (budgetReceivers.isNotEmpty()) {
                queryBuilder
                    .append("(`Transaction`.ReceiverReceiverID IN (")
                    .append(budgetReceivers.joinToString(",") { "unhex('${it.id.toHexString()}')" })
                    .append("))")
            }
            if (hasNullReceiver) {
                if (budgetReceivers.isNotEmpty())
                    queryBuilder.append(" OR ")
                queryBuilder.append("(`Transaction`.ReceiverReceiverID IS NULL)")
            }
            queryBuilder.append(")")
        }
        if (budgetTags.isNotEmpty()) {
            queryBuilder
                .append(" AND (")
                .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`Transaction`.TransactionID)")
                .append(" AND (TagTransaction.TagId IN (")
                .append(budgetTags.joinToString(",") { "unhex('${it.toHexString()}')" })
                .append("))")
                .append(") > 0")
                .append(")")
        }
        var sum = db.transactionDao.sumTransactions(
            RoomRawQuery(
                queryBuilder.toString()
            ) {
                it.bindText(1, DateTypeConverter.toString(startDate))
                it.bindText(2, DateTypeConverter.toString(endDate))
            })

        // Summing splits
        queryBuilder =
            StringBuilder("SELECT total(Split.Amount * ($currencyRateStatement)) FROM Split JOIN `Transaction` ON Split.ParentTransactionTransactionID=`Transaction`.TransactionID JOIN Account ON (`Transaction`.AccountAccountID=Account.AccountID)")
        queryBuilder.append(" WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Account.ConsiderBalance=1)")
        if (budgetAccounts.isNotEmpty()) {
            queryBuilder
                .append(" AND (`Transaction`.AccountAccountID IN (")
                .append(budgetAccounts.joinToString(",") { "unhex('${it.id.toHexString()}')" })
                .append("))")
        }
        queryBuilder
            .append(" AND (Split.CategoryCategoryID IN (")
            .append(categoriesFilter(budgetCategories))
            .append("))")
        if (budgetProjects.isNotEmpty()) {
            queryBuilder.append(" AND (")
            if (budgetProjects.isNotEmpty()) {
                queryBuilder
                    .append("(Split.ProjectProjectID IN (")
                    .append(budgetProjects.joinToString(",") { "unhex('${it.id.toHexString()}')" })
                    .append("))")
            }
            if (hasNullProject) {
                if (budgetProjects.isNotEmpty()) queryBuilder.append(" OR ")
                queryBuilder.append("(Split.ProjectProjectID IS NULL)")
            }
            queryBuilder.append(")")
        }
        sum += db.transactionDao.sumTransactions(RoomRawQuery(queryBuilder.toString()) {
            it.bindText(1, DateTypeConverter.toString(startDate))
            it.bindText(2, DateTypeConverter.toString(endDate))
        })

        return sum
    }
}
