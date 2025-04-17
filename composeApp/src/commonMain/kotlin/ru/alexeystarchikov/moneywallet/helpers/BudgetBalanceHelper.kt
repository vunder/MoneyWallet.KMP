package ru.alexeystarchikov.moneywallet.helpers

import androidx.room.RoomRawQuery
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import kotlin.uuid.Uuid

object BudgetBalanceHelper {
    suspend fun getBudgetBalance(
        budget: Budget,
        db: IMoneyWalletDatabase,
        date: LocalDateTime
    ): BigDecimal {
        val helper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate, date)
        return getBudgetBalance(budget.id, db, helper.dateStart, helper.dateEnd)
    }

    suspend fun getBudgetBalance(
        budgetId: Uuid,
        db: IMoneyWalletDatabase,
        startDate: LocalDateTime?,
        endDate: LocalDateTime?
    ): BigDecimal {
        val budgetAccounts = db.budgetDao.getAccounts(budgetId)
        val budgetCategories = db.budgetDao.getCategories(budgetId)
        val budgetProjects: List<Project?> =
            db.budgetDao.getProjects(budgetId) + if (db.budgetDao.hasNullProject(budgetId)) listOf<Project?>(
                null
            ) else emptyList()
        val budgetReceivers: List<Receiver?> =
            db.budgetDao.getReceivers(budgetId) + if (db.budgetDao.hasNullReceiver(budgetId)) listOf<Receiver?>(
                null
            ) else emptyList()

        //Summing transactions
        var queryBuilder =
            StringBuilder("SELECT TOTAL(`Transaction`.Amount * ($currencyRateStatement)) FROM `Transaction` JOIN Account ON (`Transaction`.AccountAccountID=Account.AccountID)")
        queryBuilder.append(" WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Account.ConsiderBalance=1)")
        if (budgetAccounts.isNotEmpty()) {
            queryBuilder
                .append(" AND (`Transaction`.AccountAccountID IN (")
                .append(budgetAccounts.joinToString(",") { "'${it.id.asString()}'" })
                .append("))")
        }
        queryBuilder
            .append(" AND (`Transaction`.CategoryCategoryID IN (")
            .append(budgetCategories.joinToString(",") { "'${it.id.asString()}'" })
            .append("))")
        if (budgetProjects.isNotEmpty()) {
            queryBuilder.append(" AND (")
            val hasNull = budgetProjects.contains(null)
            if (budgetProjects.filterNotNull().isNotEmpty()) {
                queryBuilder
                    .append("(`Transaction`.ProjectProjectID IN (")
                    .append(
                        budgetProjects.filterNotNull()
                            .joinToString(",") { "'${it.id.asString()}'" })
                    .append("))")
            }
            if (hasNull) {
                if (budgetProjects.size > 1) queryBuilder.append(" OR ")
                queryBuilder.append("(`Transaction`.ProjectProjectID IS NULL)")
            }
            queryBuilder.append(")")
        }
        if (budgetReceivers.isNotEmpty()) {
            queryBuilder.append(" AND (")
            val hasNull = budgetReceivers.contains(null)
            if (budgetReceivers.filterNotNull().isNotEmpty()) {
                queryBuilder
                    .append("(`Transaction`.ReceiverReceiverID IN (")
                    .append(
                        budgetReceivers.filterNotNull()
                            .joinToString(",") { "'${it.id.asString()}'" })
                    .append("))")
            }
            if (hasNull) {
                if (budgetReceivers.size > 1) queryBuilder.append(" OR ")
                queryBuilder.append("(`Transaction`.ReceiverReceiverID IS NULL)")
            }
            queryBuilder.append(")")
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
                .append(budgetAccounts.joinToString(",") { "'${it.id.asString()}'" })
                .append("))")
        }
        queryBuilder
            .append(" AND (Split.CategoryCategoryID IN (")
            .append(budgetCategories.joinToString(",") { "'${it.id.asString()}'" })
            .append("))")
        if (budgetProjects.isNotEmpty()) {
            queryBuilder.append(" AND (")
            val hasNull = budgetProjects.contains(null)
            if (budgetProjects.filterNotNull().isNotEmpty()) {
                queryBuilder
                    .append("(Split.ProjectProjectID IN (")
                    .append(
                        budgetProjects.filterNotNull()
                            .joinToString(",") { "'${it.id.asString()}'" })
                    .append("))")
            }
            if (hasNull) {
                if (budgetProjects.size > 1) queryBuilder.append(" OR ")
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
