package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.annotation.SuppressLint;
import android.app.Activity;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.preference.PreferenceManager;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.AsyncTask;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Reports.InMemorySharedPreferences;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ConfirmStatus;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportFrequency;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class CustomReportViewModel extends AndroidViewModel {

    static final int MAX_PARENT_LEVEL = 128;

    private MutableLiveData<List<? extends ChartItem>> reportItemsData = new MutableLiveData<>();
    private MutableLiveData<Integer> progressData = new MutableLiveData<>();

    protected ReportConfiguration configuration;
    protected MoneyWalletDatabase database;
    protected boolean preserveDecimals;

    private ReportPresenter presenter;

    private MutableLiveData<String> reportTitleData = new MutableLiveData<>();
    private MutableLiveData<String> totalValueTextData = new MutableLiveData<>();
    private MutableLiveData<ChartItem> selectedChartItemData = new MutableLiveData<>();
    private List<? extends ChartItem> reportItems;

    @Inject
    public CustomReportViewModel(Application application, MoneyWalletDatabase database) {
        super(application);
        this.database = database;
    }

    public void setPresenter(ReportPresenter presenter, Activity activity, boolean preserveDecimals) {
        setPresenter(presenter, activity, false, preserveDecimals);
    }

    public void setPresenter(ReportPresenter presenter, Context context, boolean reCreate, boolean preserveDecimals) {
        this.presenter = presenter;
        this.preserveDecimals = preserveDecimals;
        reportTitleData.postValue(presenter.Name);
        if (configuration == null || reCreate) {
            configuration = new ReportConfiguration(
                    InMemorySharedPreferences.fromSharedPreferences(
                            context.getSharedPreferences(
                                    String.format(
                                            "Report_%s_%s",
                                            this.getClass().getName(),
                                            (StringUtils.isEmpty(presenter.ConfigName)
                                                    ? "Default"
                                                    : presenter.ConfigName)
                                    ),
                                    Context.MODE_PRIVATE)
                    )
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

    public ReportPresenter getPresenter() {
        return presenter;
    }

    public List<? extends ChartItem> getReportItems() {
        return this.reportItems;
    }

    protected void setResults(List<? extends ChartItem> results) {
        this.reportItems = results;
        reportItemsData.postValue(results);
    }

    protected void setProgress(Integer progress) {
        progressData.postValue(progress);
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
            query
                    .append("(")
                    .append(field)
                    .append(" IN (")
                    .append(Arrays.toString(ids).replace("[", "").replace("]", ""))
                    .append("))");
            if (includeEmpty) {
                query
                        .append(" OR (")
                        .append(field)
                        .append(" IS NULL)");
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

    void applyTagsFilter(StringBuilder query) {
        boolean without = configuration.withoutTags();
        int[] ids = configuration.getTags();
        if (!without || ids != null) {
            query.append(" AND (");
            query.append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`Transaction`.TransactionID)");
            if (ids != null) {
                query
                        .append("AND (TagTransaction.TagId IN (")
                        .append(Arrays.toString(ids).replace("[", "").replace("]", ""))
                        .append("))");
            }
            query
                    .append(")")
                    .append(without ? ">=" : ">")
                    .append("0)");
        }
    }

    void getAllDateRange(Date[] dates) {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(database.getTransactionDao().getMinDate());
        DateTimeHelper.resetTime(calendar);
        dates[0] = calendar.getTime();

        calendar.setTime(dates[1] = database.getTransactionDao().getMaxDate());
        DateTimeHelper.resetTime(calendar);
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
        boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getApplication()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
        Currency currency = (currencyId > 0)
                ? database.getCurrencyDao().get(currencyId)
                : database.getCurrencyDao().getMainCurrency();
        currency.setPreserveDecimals(preserveDecimals);
        return currency;
    }

    public ReportConfiguration getConfiguration() {
        return configuration;
    }

    public void saveNewReport(Context context, ReportPresenter presenter) {
        this.presenter = presenter;
        saveCurrentConfiguration(context);
        setPresenter(presenter, context, true, preserveDecimals);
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
