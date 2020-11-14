package ru.alexeystarchikov.moneywallet.helpers

import android.text.TextUtils
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper.currencyRateStatement
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter.toString
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import java.math.BigDecimal
import java.util.*

object BudgetBalanceHelper {
    fun getBudgetBalance(budget: Budget, db: MoneyWalletDatabase): BigDecimal {
        val helper = BudgetTypeHelper(budget.type, budget.startDate, budget.endDate)
        return getBudgetBalance(budget.id, db, helper.dateStart, helper.dateEnd)
    }

    fun getBudgetBalance(budgetId: Int, db: MoneyWalletDatabase, startDate: Date?, endDate: Date?): BigDecimal {
        val budgetAccounts = db.budgetDao.getAccounts(budgetId)
        val budgetCategories = db.budgetDao.getCategories(budgetId)
        val budgetProjects: List<Project?> = db.budgetDao.getProjects(budgetId)
        val budgetReceivers: List<Receiver?> = db.budgetDao.getReceivers(budgetId)

        //Summing transactions
        var queryBuilder = StringBuilder("SELECT TOTAL(`Transaction`.Amount * ($currencyRateStatement)) FROM `Transaction` JOIN Account ON (`Transaction`.AccountAccountID=Account.AccountID)")
        queryBuilder.append(" WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Account.ConsiderBalance=1)")
        var ids: Array<String?>
        if (budgetAccounts.isNotEmpty()) {
            queryBuilder
                    .append(" AND (`Transaction`.AccountAccountID IN (")
                    .append(budgetAccounts.joinToString(",") { it.id.toString() })
                    .append("))")
        }
        ids = arrayOfNulls(budgetCategories.size)
        for (i in budgetCategories.indices) {
            ids[i] = Integer.toString(budgetCategories[i].id)
        }
        queryBuilder
                .append(" AND (`Transaction`.CategoryCategoryID IN (")
                .append(TextUtils.join(",", ids))
                .append("))")
        if (!budgetProjects.isEmpty()) {
            queryBuilder.append(" AND (")
            val hasNull = budgetProjects.contains(null)
            if (!hasNull || budgetProjects.size > 1) {
                ids = arrayOfNulls(if (hasNull) budgetProjects.size - 1 else budgetProjects.size)
                var index = 0
                for (project in budgetProjects) {
                    if (project != null) {
                        ids[index++] = Integer.toString(project.id)
                    }
                }
                queryBuilder
                        .append("(`Transaction`.ProjectProjectID IN (")
                        .append(TextUtils.join(",", ids))
                        .append("))")
            }
            if (hasNull) {
                if (budgetProjects.size > 1) queryBuilder.append(" OR ")
                queryBuilder.append("(`Transaction`.ProjectProjectID IS NULL)")
            }
            queryBuilder.append(")")
        }
        if (!budgetReceivers.isEmpty()) {
            queryBuilder.append(" AND (")
            val hasNull = budgetReceivers.contains(null)
            if (!hasNull || budgetReceivers.size > 1) {
                ids = arrayOfNulls(if (hasNull) budgetReceivers.size - 1 else budgetReceivers.size)
                var index = 0
                for (receiver in budgetReceivers) {
                    if (receiver != null) {
                        ids[index++] = Integer.toString(receiver.id)
                    }
                }
                queryBuilder
                        .append("(`Transaction`.ReceiverReceiverID IN (")
                        .append(TextUtils.join(",", ids))
                        .append("))")
            }
            if (hasNull) {
                if (budgetReceivers.size > 1) queryBuilder.append(" OR ")
                queryBuilder.append("(`Transaction`.ReceiverReceiverID IS NULL)")
            }
            queryBuilder.append(")")
        }
        var cursor = db.query(queryBuilder.toString(), arrayOf(toString(startDate), toString(endDate)))
        var sum = 0.0
        if (cursor.moveToNext()) {
            sum = cursor.getDouble(0)
        }
        cursor.close()
        //Summing splits
        queryBuilder = StringBuilder(String.format("SELECT total(Split.Amount * (%s)) FROM Split JOIN `Transaction` ON Split.ParentTransactionTransactionID=`Transaction`.TransactionID JOIN Account ON (`Transaction`.AccountAccountID=Account.AccountID)", currencyRateStatement))
        queryBuilder.append(" WHERE (`Transaction`.Date>=?) AND (`Transaction`.Date<?) AND (Account.ConsiderBalance=1)")
        if (!budgetAccounts.isEmpty()) {
            ids = arrayOfNulls(budgetAccounts.size)
            for (i in budgetAccounts.indices) {
                ids[i] = Integer.toString(budgetAccounts[i].id)
            }
            queryBuilder
                    .append(" AND (`Transaction`.AccountAccountID IN (")
                    .append(TextUtils.join(",", ids))
                    .append("))")
        }
        ids = arrayOfNulls(budgetCategories.size)
        for (i in budgetCategories.indices) {
            ids[i] = Integer.toString(budgetCategories[i].id)
        }
        queryBuilder
                .append(" AND (Split.CategoryCategoryID IN (")
                .append(TextUtils.join(",", ids))
                .append("))")
        if (!budgetProjects.isEmpty()) {
            queryBuilder.append(" AND (")
            val hasNull = budgetProjects.contains(null)
            if (!hasNull || budgetProjects.size > 1) {
                ids = arrayOfNulls(if (hasNull) budgetProjects.size - 1 else budgetProjects.size)
                var index = 0
                for (project in budgetProjects) {
                    if (project != null) {
                        ids[index++] = Integer.toString(project.id)
                    }
                }
                queryBuilder
                        .append("(Split.ProjectProjectID IN (")
                        .append(TextUtils.join(",", ids))
                        .append("))")
            }
            if (hasNull) {
                if (budgetProjects.size > 1) queryBuilder.append(" OR ")
                queryBuilder.append("(Split.ProjectProjectID IS NULL)")
            }
            queryBuilder.append(")")
        }
        cursor = db.query(queryBuilder.toString(), arrayOf(toString(startDate), toString(endDate)))
        if (cursor.moveToNext()) {
            sum += cursor.getDouble(0)
        }
        cursor.close()
        return BigDecimal.valueOf(sum)
    }
}
