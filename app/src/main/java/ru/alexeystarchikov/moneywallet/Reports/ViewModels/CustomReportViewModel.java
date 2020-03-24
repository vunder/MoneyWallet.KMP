package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.annotation.SuppressLint;
import android.app.Activity;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.AsyncTask;

import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.DateTimeUtils;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ConfirmStatus;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportFrequency;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class CustomReportViewModel extends ViewModel {

    static final int MAX_PARENT_LEVEL = 128;

    MutableLiveData<List<? extends ChartItem>> reportItemsData = new MutableLiveData<>();
    MutableLiveData<Integer> progressData = new MutableLiveData<>();

    protected ReportConfiguration configuration;
    protected MoneyWalletDatabase database;

    private ReportPresenter presenter;

    private MutableLiveData<String> reportTitleData = new MutableLiveData<>();
    private MutableLiveData<String> totalValueTextData = new MutableLiveData<>();
    private MutableLiveData<ChartItem> selectedChartItemData = new MutableLiveData<>();

    @Inject
    public CustomReportViewModel(MoneyWalletDatabase database) {
        this.database = database;
    }

    public void setPresenter(ReportPresenter presenter, Activity activity) {
        setPresenter(presenter, activity, false);
    }

    public void setPresenter(ReportPresenter presenter, Activity activity, boolean reCreate) {
        this.presenter = presenter;
        reportTitleData.postValue(presenter.Name);
        if (configuration == null || reCreate) {
            configuration = new ReportConfiguration(
                    activity.getSharedPreferences(
                            String.format(
                                    "Report_%s_%s",
                                    this.getClass().getName(),
                                    (StringUtils.isEmpty(presenter.ConfigName)
                                            ? "Default"
                                            : presenter.ConfigName)
                            ),
                            Context.MODE_PRIVATE)
            );
        }
    }

    public LiveData<List<? extends ChartItem>> chartItems() {
        return reportItemsData;
    }

    public LiveData<String> totalValueText() {
        return totalValueTextData;
    }

    public LiveData<String> reportTitle() {
        return reportTitleData;
    }

    public LiveData<Integer> progress() {
        return progressData;
    }

    public LiveData<ChartItem> selectedChartItem() {
        return selectedChartItemData;
    }

    void updateInternal() {
    }

    void updateTotalValueText(String value) {
        totalValueTextData.postValue(value);
    }

    @SuppressLint("StaticFieldLeak")
    class ReportUpdateTask extends AsyncTask<Void, Integer, Void> {

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            progressData.postValue(0);
        }

        @Override
        protected Void doInBackground(Void... params) {
            updateInternal();
            return null;
        }

        @Override
        protected void onPostExecute(Void result) {
            super.onPostExecute(result);
            progressData.postValue(null);
        }

        @Override
        protected void onCancelled() {
            super.onCancelled();
            progressData.postValue(null);
        }
    }

    public void refresh() {
        new ReportUpdateTask().execute();
    }

    //Filters
    void applyAccountsFilter(StringBuilder query) {
        int[] accounts = configuration.getAccounts();
        if (accounts != null && accounts.length > 0) {
            query.append("AND (`Transaction`.AccountAccountID IN (");
            for (int i = 0; i < accounts.length - 1; ++i) {
                query.append(accounts[i]).append(", ");
            }
            query.append(accounts[accounts.length - 1]).append("))").append("\n");
        }
    }

    void applyReceiversFilter(StringBuilder query) {
        applyListCondition(
                query,
                configuration.getReceivers(),
                configuration.considerEmptyReceiver(),
                "`Transaction`.ReceiverReceiverID"
        );
    }

    boolean applyCategoriesFilter(StringBuilder query, String table) {
        return applyListCondition(
                query,
                configuration.getCategories(),
                configuration.considerEmptyCategory(),
                "`" + table + "`.CategoryCategoryID"
        );
    }

    boolean applyProjectsFilter(StringBuilder query, String table) {
        return applyListCondition(
                query,
                configuration.getProjects(),
                configuration.considerEmptyProject(),
                "`" + table + "`.ProjectProjectID"
        );
    }

    private boolean applyListCondition(StringBuilder query, int[] ids, boolean includeEmpty, String field) {
        if (includeEmpty && (ids == null || ids.length == 0)) {
            return false;
        }
        query.append(" AND (");
        if (ids != null && ids.length > 0) {
            query.append("(").append(field).append(" IN (");
            for (int i = 0; i < ids.length - 1; ++i) {
                query.append(ids[i]).append(", ");
            }
            query.append(ids[ids.length - 1]).append("))");
            if (includeEmpty) {
                query.append(" OR (").append(field).append(" IS NULL)");
            }
        } else {
//            if (includeEmpty) {
//                query.append("(").append(field).append(" IS NULL)");
//            } else {
            query.append("(NOT ").append(field).append(" IS NULL)");
//            }
        }
        query.append(")\n");
        return true;
    }

    void applyConfirmationFilter(StringBuilder query) {
        ConfirmStatus status = configuration.confirmation();
        if (status != ConfirmStatus.AnyTransaction) {
            query.append(" AND (\"Transaction\".IsConfirmed=");
            if (status == ConfirmStatus.ConfirmedTransactions) {
                query.append("1");
            } else {
                query.append("0");
            }
            query.append(")");
        }
    }

    void getAllDateRange(Date[] dates) {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(database.getTransactionDao().getMinDate());
        DateTimeUtils.resetTime(calendar);
        dates[0] = calendar.getTime();

        calendar.setTime(dates[1] = database.getTransactionDao().getMaxDate());
        DateTimeUtils.resetTime(calendar);
        calendar.add(Calendar.MONTH, 1);
        calendar.add(Calendar.MILLISECOND, -1);
        dates[1] = calendar.getTime();
    }

    //Settings
    public ReportSettings[] GetReportSettings() {
        return null;
    }

    public Currency reportCurrency() {
        int currencyId = configuration.getCurrencyId();
        return (currencyId > 0)
                ? database.getCurrencyDao().get(currencyId)
                : database.getCurrencyDao().getMainCurrency();
    }

    public ReportConfiguration getConfiguration() {
        return configuration;
    }

    public void saveCurrentConfiguration(Context context) {
        String reportKey = String.format(
                "Report_%s_%s",
                this.getClass().getName(),
                (StringUtils.isEmpty(presenter.ConfigName)
                        ? "Default"
                        : presenter.ConfigName)
        );
        SharedPreferences preferences = context.getSharedPreferences(
                reportKey,
                Context.MODE_PRIVATE
        );
        configuration.saveTo(preferences);
        updateContainer(context);
    }

    private void updateContainer(Context context) {
//        SharedPreferences customReportsPrefs = context.getSharedPreferences(PreferencesHelper.CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE);
//        String configName = StringUtils.isEmpty(presenter.ConfigName)
//                ? "Default"
//                : presenter.ConfigName;
//        String className = this.getClass().getName();
//        boolean found = false;
//        int count = customReportsPrefs.getInt("Count", 0);
//        for (int i = 0; i < count; ++i) {
//            if (customReportsPrefs.getString("ConfigName" + i, "").equals(configName)
//                    && customReportsPrefs.getString("Class" + i, "").equals(className)) {
//                found = true;
//                break;
//            }
//        }
//        if (!found) {
//            customReportsPrefs.edit()
//                    .putString("ConfigName" + count, configName)
//                    .putString("Name" + count, presenter.Name)
//                    .putString("Class" + count, className)
//                    .putInt("Count", count + 1)
//                    .apply();
//        }
    }

    ReportDateRange getDefaultDateRange() {
        return ReportDateRange.Months3;
    }

    public ReportDateRange getDateRange() {
        return configuration.getDateRange(getDefaultDateRange());
    }

    public void setDateRange(ReportDateRange value) {
        configuration.setDateRange(value, getDefaultDateRange());
    }

    public void getDates(Date[] dates) {
        configuration.getDateRange(dates, getDefaultDateRange());
    }

    private ReportFrequency getDefaultFrequency() {
        return ReportFrequency.Month;
    }

    public ReportFrequency getFrequency() {
        return configuration.reportFrequency(getDefaultFrequency());
    }

    //View settings
    public boolean hasLineView() {
        return false;
    }

    public boolean hasBarView() {
        return false;
    }

    public boolean hasPieView() {
        return false;
    }

    public boolean hasListView() {
        return false;
    }

    public void setChartItem(ChartItem chartItem) {
        if (this instanceof ReportItemTransaction) {
            selectedChartItemData.postValue(chartItem);
        }
    }
}
