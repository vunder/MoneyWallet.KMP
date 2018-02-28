package ru.alexeystarchikov.moneywallet.helpers;

import android.database.Cursor;
import android.text.TextUtils;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Budget;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;

public class BudgetBalanceHelper {

    public static BigDecimal getBudgetBalance(int budgetId, MoneyWalletDatabase db) {
        Budget budget = db.getBudgetDao().get(budgetId);
        List<Account> budgetAccounts = db.getBudgetDao().getAccounts(budgetId);
        List<Category> budgetCategories = db.getBudgetDao().getCategories(budgetId);
        List<Project> budgetProjects = db.getBudgetDao().getProjects(budgetId);
        List<Receiver> budgetReceivers = db.getBudgetDao().getReceivers(budgetId);

        //Summing transactions
        StringBuilder queryBuilder = new StringBuilder(String.format("SELECT TOTAL(\"Transaction\".Amount * (%s)) FROM \"Transaction\" JOIN Account ON (\"Transaction\".AccountAccountID=Account.AccountID)", SQLQueryHelper.getCurrencyRateStatement()));
        queryBuilder.append(" WHERE (\"Transaction\".Date>=?) AND (\"Transaction\".Date<?) AND (Account.ConsiderBalance=1)");
        String[] ids;
        if (!budgetAccounts.isEmpty()) {
            ids = new String[budgetAccounts.size()];
            for (int i = 0; i < budgetAccounts.size(); ++i) {
                ids[i] = Integer.toString(budgetAccounts.get(i).getId());
            }
            queryBuilder
                    .append(" AND (\"Transaction\".AccountAccountID IN (")
                    .append(TextUtils.join(",", ids))
                    .append("))");
        }
        ids = new String[budgetCategories.size()];
        for (int i = 0; i < budgetCategories.size(); ++i) {
            ids[i] = Integer.toString(budgetCategories.get(i).getId());
        }
        queryBuilder
                .append(" AND (\"Transaction\".CategoryCategoryID IN (")
                .append(TextUtils.join(",", ids))
                .append("))");
        if (!budgetProjects.isEmpty()) {
            queryBuilder.append(" AND (");
            boolean hasNull = budgetProjects.contains(null);
            if (!hasNull || budgetProjects.size() > 1) {
                ids = new String[hasNull ? budgetProjects.size() - 1 : budgetProjects.size()];
                int index = 0;
                for (Project project : budgetProjects) {
                    if (project != null) {
                        ids[index++] = Integer.toString(project.getId());
                    }
                }
                queryBuilder
                        .append("(\"Transaction\".ProjectProjectID IN (")
                        .append(TextUtils.join(",", ids))
                        .append("))");
            }
            if (hasNull)
            {
                if (budgetProjects.size() > 1)
                    queryBuilder.append(" OR ");
                queryBuilder.append("(\"Transaction\".ProjectProjectID IS NULL)");
            }
            queryBuilder.append(")");
        }
        if (!budgetReceivers.isEmpty()) {
            queryBuilder.append(" AND (");
            boolean hasNull = budgetReceivers.contains(null);
            if (!hasNull || budgetReceivers.size() > 1) {
                ids = new String[hasNull ? budgetReceivers.size() - 1 : budgetReceivers.size()];
                int index = 0;
                for (Receiver receiver : budgetReceivers) {
                    if (receiver != null) {
                        ids[index++] = Integer.toString(receiver.getId());
                    }
                }
                queryBuilder
                        .append("(\"Transaction\".ReceiverReceiverID IN (")
                        .append(TextUtils.join(",", ids))
                        .append("))");
            }
            if (hasNull)
            {
                if (budgetReceivers.size() > 1)
                    queryBuilder.append(" OR ");
                queryBuilder.append("(\"Transaction\".ReceiverReceiverID IS NULL)");
            }
            queryBuilder.append(")");
        }
        BudgetTypeHelper budgetTypeHelper = new BudgetTypeHelper(budget.getType(), budget.getStartDate(), budget.getEndDate());
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        Cursor cursor = db.getOpenHelper().getReadableDatabase().query(queryBuilder.toString(), new Object[] { sdf.format(budgetTypeHelper.getDateStart()), sdf.format(budgetTypeHelper.getDateEnd()) });
        double sum = 0;
        if (cursor.moveToNext()) {
            sum = cursor.getDouble(0);
        }
        //Summing splits
        queryBuilder = new StringBuilder(String.format("SELECT total(Split.Amount * (%s)) FROM Split JOIN \"Transaction\" ON Split.ParentTransactionTransactionID=\"Transaction\".TransactionID JOIN Account ON (\"Transaction\".AccountAccountID=Account.AccountID)", SQLQueryHelper.getCurrencyRateStatement()));
        queryBuilder.append(" WHERE (\"Transaction\".Date>=?) AND (\"Transaction\".Date<?) AND (Account.ConsiderBalance=1)");
        if (!budgetAccounts.isEmpty()) {
            ids = new String[budgetAccounts.size()];
            for (int i = 0; i < budgetAccounts.size(); ++i) {
                ids[i] = Integer.toString(budgetAccounts.get(i).getId());
            }
            queryBuilder
                    .append(" AND (\"Transaction\".AccountAccountID IN (")
                    .append(TextUtils.join(",", ids))
                    .append("))");
        }
        ids = new String[budgetCategories.size()];
        for (int i = 0; i < budgetCategories.size(); ++i) {
            ids[i] = Integer.toString(budgetCategories.get(i).getId());
        }
        queryBuilder
                .append(" AND (Split.CategoryCategoryID IN (")
                .append(TextUtils.join(",", ids))
                .append("))");
        if (!budgetProjects.isEmpty()) {
            queryBuilder.append(" AND (");
            boolean hasNull = budgetProjects.contains(null);
            if (!hasNull || budgetProjects.size() > 1) {
                ids = new String[hasNull ? budgetProjects.size() - 1 : budgetProjects.size()];
                int index = 0;
                for (Project project : budgetProjects) {
                    if (project != null) {
                        ids[index++] = Integer.toString(project.getId());
                    }
                }
                queryBuilder
                        .append("(Split.ProjectProjectID IN (")
                        .append(TextUtils.join(",", ids))
                        .append("))");
            }
            if (hasNull)
            {
                if (budgetProjects.size() > 1)
                    queryBuilder.append(" OR ");
                queryBuilder.append("(Split.ProjectProjectID IS NULL)");
            }
            queryBuilder.append(")");
        }
        cursor = db.getOpenHelper().getReadableDatabase().query(queryBuilder.toString(), new Object[] { sdf.format(budgetTypeHelper.getDateStart()), sdf.format(budgetTypeHelper.getDateEnd()) });
        if (cursor.moveToNext()) {
            sum += cursor.getDouble(0);
        }

        return BigDecimal.valueOf(sum);
    }

}
