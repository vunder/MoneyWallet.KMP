package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.database.Cursor;
import android.util.Log;

import androidx.sqlite.db.SimpleSQLiteQuery;
import androidx.sqlite.db.SupportSQLiteQuery;

import com.microsoft.appcenter.analytics.Analytics;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.IntegerUtils;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.models.Project;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ProjectChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class ProjectsReportViewModel extends CustomReportViewModel implements ReportItemTransaction {

    protected static final String TAG = ProjectsReportViewModel.class.getSimpleName();

    @Inject
    public ProjectsReportViewModel(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[]{
                ReportSettings.AtLeastOneProject, ReportSettings.SplitProjects, ReportSettings.Dates,
                ReportSettings.Accounts, ReportSettings.Receivers, ReportSettings.Categories,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
                ReportSettings.Tags
        };
    }

    @Override
    public void updateInternal() {
        if (database.getTransactionDao().noTransactions())
            return;

        //Projects
        int[] projectIds = configuration.getProjects();
        List<Project> projects;
        if (projectIds == null) {
            projects = database.getProjectDao().all();
        } else {
            projects = new ArrayList<>();
            for (int projectId : projectIds) {
                Project project = database.getProjectDao().get(projectId);
                if (project != null) {
                    projects.add(project);
                }
            }
        }
        boolean splitProjects = configuration.splitProjects();
        //Date range
        Date[] dates = new Date[2];
        if (!configuration.isAllTheTime(this.getDateRange())) {
            configuration.getDateRange(dates, this.getDateRange());
        } else {
            getAllDateRange(dates);
        }
        //Currency
        int currencyId = configuration.getCurrencyId();
        Currency currency = currencyId > -1
                ? database.getCurrencyDao().get(currencyId)
                : database.getCurrencyDao().getMainCurrency();
        currency.setPreserveDecimals(preserveDecimals);

        StringBuilder transactionsConditions = new StringBuilder("`Transaction`.ProjectProjectID=?");
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(transactionsConditions);
        applyReceiversFilter(transactionsConditions);
        applyCategoriesFilter(transactionsConditions, "Transaction");
        applyConfirmationFilter(transactionsConditions);
        applyTagsFilter(transactionsConditions);
        transactionsConditions.append(" AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)");

        StringBuilder splitsConditions = new StringBuilder("(Split.ProjectProjectID=?)");
        splitsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        splitsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(splitsConditions);
        applyReceiversFilter(splitsConditions);
        applyCategoriesFilter(splitsConditions, "Split");
        applyConfirmationFilter(splitsConditions);

        String currencyStatement = currency.isMain()
                ? SQLQueryHelper.getCurrencyRateStatement()
                : String.format(
                "(%s) / (%s)",
                SQLQueryHelper.getCurrencyRateStatement(),
                SQLQueryHelper.getCurrencyRateStatementForCurrency(Integer.toString(currency.getId())));

        String transactionsQuery = String.format("SELECT total(`Transaction`.Amount * (%s)) FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", currencyStatement, transactionsConditions);
        String splitsQuery = String.format("SELECT total(Split.Amount * (%s)) FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", currencyStatement, splitsConditions);

        List<ProjectChartItem> items = new ArrayList<>();
        for (int i = 0; i < projects.size(); ++i) {
            Project project = projects.get(i);
            if (project != null) {
                //Transactions
                Cursor cursor;
                try {
                    cursor = database.query(
                            transactionsQuery,
                            new Object[]{project.getId(), DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1])});
                } catch (Exception e) {
                    Map<String, String> properties = new HashMap<>();
                    properties.put("Project", project.getFullName());
                    properties.put("Query", transactionsQuery);
                    properties.put("dates[0]", Objects.requireNonNull(DateTypeConverter.toString(dates[0])));
                    properties.put("dates[1]", Objects.requireNonNull(DateTypeConverter.toString(dates[1])));
                    Analytics.trackEvent("Project item transactions query error", properties);

                    Log.e(TAG, "Project item transactions query error");
                    Log.e(TAG, "Project: " + project.getFullName());
                    Log.e(TAG, "Query: " + transactionsQuery);
                    Log.e(TAG, "Dates: " + DateTypeConverter.toString(dates[0]) + ", " + DateTypeConverter.toString(dates[1]));
                    throw e;
                }
                BigDecimal sum = BigDecimal.ZERO;
                if (cursor.moveToNext()) {
                    sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                }
                cursor.close();
                //Splits
                if (!StringUtils.isEmpty(splitsQuery)) {
                    try {
                        cursor = database.query(
                                splitsQuery,
                                new Object[]{project.getId(), DateTypeConverter.toString(dates[0]), DateTypeConverter.toString(dates[1])});
                    } catch (Exception e) {
                        Map<String, String> properties = new HashMap<>();
                        properties.put("Project", project.getFullName());
                        properties.put("Query", splitsQuery);
                        properties.put("dates[0]", Objects.requireNonNull(DateTypeConverter.toString(dates[0])));
                        properties.put("dates[1]", Objects.requireNonNull(DateTypeConverter.toString(dates[1])));
                        Analytics.trackEvent("Project item splits query error", properties);

                        Log.e(TAG, "Project item splits query error");
                        Log.e(TAG, "Project: " + project.getFullName());
                        Log.e(TAG, "Query: " + splitsQuery);
                        Log.e(TAG, "Dates: " + DateTypeConverter.toString(dates[0]) + ", " + DateTypeConverter.toString(dates[1]));
                        throw e;
                    }
                    if (cursor.moveToNext()) {
                        sum = sum.add(BigDecimal.valueOf(cursor.getDouble(0)));
                    }
                    cursor.close();
                }

                ProjectChartItem item = new ProjectChartItem(project.getId());
                item.Title = project.getName();
                item.Value = sum;
                items.add(item);
            }

            setProgress((int) ((double) i / projects.size() * 100));
        }

        //Summing subprojects
        for (int i = 0; i < items.size(); ++i) {
            ProjectChartItem item = items.get(i);
            item.ValueWithChildren = sumSubprojects(projects.get(i), items, projects, 0);
            if (!splitProjects) {
                //Only root projects. To view sum with children reassigning value
                item.Value = item.ValueWithChildren;
            }
            item.ValueText = currency.amountToText(item.Value);
        }

        //Removing items with zero values
        int i = 0;
        while (i < items.size()) {
            ProjectChartItem item = items.get(i);
            if (item.Value.compareTo(BigDecimal.ZERO) == 0 && (!splitProjects || item.ValueWithChildren.compareTo(BigDecimal.ZERO) == 0)) {
                items.remove(i);
                projects.remove(i);
            } else {
                ++i;
            }
        }

        if (!splitProjects) {
            //Removing subprojects
            i = 0;
            Set<Integer> indicesToRemove = new HashSet<>();
            for (int i = 0; i < projects.size(); ++i) {
                Project project = projects.get(i);
                for (Project item : projects) {
                    if (project != item && !IntegerUtils.valueChanged(project.getParentId(), item.getId()) && !indicesToRemove.contains(i)) {
                        indicesToRemove.add(i);
                    }
                }
            }
            int shift = 0;
            for (int indexToRemove : indicesToRemove) {
                int index = indexToRemove - shift++;
                items.remove(index);
                projects.remove(index);
            }
            // i = 0;
            // while (i < projects.size()) {
            //     if (projects.get(i).getParentId() != null) {
            //         items.remove(i);
            //         projects.remove(i);
            //     } else {
            //         ++i;
            //     }
            // }
        }
        //Reordering projects as a tree
        List<Project> newList = new ArrayList<>();
        for (Project project : projects) {
            if (project.getParentId() == null) {
                newList.add(project);
            }
        }
        Collections.sort(newList, (c1, c2) -> c1.getName().compareTo(c2.getName()));

        int[] index = {0};
        for (Project project : newList) {
            reorderProject(project, index, items, 0);
        }

        setResults(items);

        //Calculating total value
        BigDecimal totalValue = BigDecimal.ZERO;
        for (i = 0; i < items.size(); ++i) {
            totalValue = totalValue.add(items.get(i).Value);
        }
        updateTotalValueText(currency.amountToText(totalValue));
    }

    @Override
    public boolean hasListView() {
        return true;
    }

    @Override
    public boolean hasPieView() {
        return true;
    }

    private ProjectChartItem findItem(int categoryId, List<ProjectChartItem> items) {
        for (int i = 0; i < items.size(); ++i) {
            ProjectChartItem item = items.get(i);
            if (item.Id == categoryId) {
                return item;
            }
        }
        return null;
    }

    private BigDecimal sumSubprojects(Project project, List<ProjectChartItem> items, List<Project> projects, int level) {
        BigDecimal result = BigDecimal.ZERO;
        if (project != null && level < MAX_PARENT_LEVEL) {
            ProjectChartItem item = findItem(project.getId(), items);
            if (item != null) {
                result = item.Value;
                for (int i = 0; i < items.size(); ++i) {
                    if (!IntegerUtils.valueChanged(projects.get(i).getParentId(), project.getId())) {
                        result = result.add(sumSubprojects(projects.get(i), items, projects, level + 1));
                    }
                }
            }
        }
        return result;
    }

    private void reorderProject(Project project, int[] index, List<ProjectChartItem> list, int level) {
        ProjectChartItem item = findItem(project.getId(), list);
        if (item != null) {
            list.remove(item);
            list.add(index[0]++, item);
            char[] prefix = new char[5 * level];
            Arrays.fill(prefix, ' ');
            item.Title = new String(prefix) + item.Title;
            List<Project> subProjects = database.getProjectDao().getSubProjects(project.getId());
            for (Project subProject : subProjects) {
                reorderProject(subProject, index, list, level + 1);
            }
        }
    }

    @Override
    public SupportSQLiteQuery createTransactionsQuery(ChartItem chartItem) {
        int[] projects;
        if (configuration.splitProjects()) {
            projects = new int[]{chartItem.Id};
        } else {
            List<Integer> ids = new ArrayList<>();
            fillProjects(chartItem.Id, ids);
            projects = new int[ids.size()];
            for (int i = 0; i < ids.size(); ++i) {
                projects[i] = ids.get(i);
            }
        }
        String formatted = Arrays.toString(projects).replace("[", "").replace("]", "");

        StringBuilder transactionsConditions = new StringBuilder(String.format("(`Transaction`.ProjectProjectID IN (%s))", formatted));
        transactionsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        transactionsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(transactionsConditions);
        applyReceiversFilter(transactionsConditions);
        applyCategoriesFilter(transactionsConditions, "Transaction");
        applyConfirmationFilter(transactionsConditions);
        applyTagsFilter(transactionsConditions);
        transactionsConditions.append("AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)");

        StringBuilder splitsConditions = new StringBuilder(String.format("(Split.ProjectProjectID IN (%s))", formatted));
        splitsConditions.append(" AND (`Transaction`.Date>=?) AND (`Transaction`.Date<?)");
        splitsConditions.append(" AND (`Transaction`.OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(splitsConditions);
        applyReceiversFilter(splitsConditions);
        applyCategoriesFilter(splitsConditions, "Split");
        applyConfirmationFilter(splitsConditions);

        String transactionsQuery = String.format("SELECT `Transaction`.* FROM `Transaction` JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", transactionsConditions);
        String splitsQuery = String.format("SELECT `Transaction`.* FROM Split JOIN `Transaction` ON `Transaction`.TransactionID=Split.ParentTransactionTransactionID JOIN Account ON Account.AccountID=`Transaction`.AccountAccountID WHERE %s", splitsConditions);

        //Date range
        Date[] dates = new Date[2];
        if (!configuration.isAllTheTime(this.getDateRange())) {
            configuration.getDateRange(dates, this.getDateRange());
        } else {
            getAllDateRange(dates);
        }

        return new SimpleSQLiteQuery(
                String.format("SELECT * FROM (%s UNION %s) GROUP BY TransactionID ORDER BY Date DESC",
                        transactionsQuery,
                        splitsQuery),
                new Object[]{
                        DateTypeConverter.toString(dates[0]),
                        DateTypeConverter.toString(dates[1]),
                        DateTypeConverter.toString(dates[0]),
                        DateTypeConverter.toString(dates[1])
                }
        );
    }

    private void fillProjects(int parentId, List<Integer> ids) {
        ids.add(parentId);
        List<Project> projects = database.getProjectDao().getSubProjects(parentId);
        for (Project project : projects) {
            fillProjects(project.getId(), ids);
        }
    }
}
