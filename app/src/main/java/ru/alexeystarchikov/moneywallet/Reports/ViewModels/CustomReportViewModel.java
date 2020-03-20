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
import ru.alexeystarchikov.moneywallet.Reports.InMemorySharedPreferences;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ConfirmStatus;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportFrequency;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration;
import ru.alexeystarchikov.moneywallet.StringUtils;

public class CustomReportViewModel extends ViewModel {

    static final int MAX_PARENT_LEVEL = 128;

    protected MoneyWalletDatabase mDatabase;
    MutableLiveData<List<? extends ChartItem>> mData = new MutableLiveData<>();
    private MutableLiveData<String> mReportTitle = new MutableLiveData<>();
    MutableLiveData<Integer> mProgress = new MutableLiveData<>();
    ReportConfiguration mConfiguration;
    private MutableLiveData<String> mTotalValueText = new MutableLiveData<>();
    private MutableLiveData<ChartItem> selectedChartItemData = new MutableLiveData<>();

    @Inject
    public CustomReportViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
    }

    public void setPresenter(ReportPresenter presenter, Activity activity) {
        setPresenter(presenter, activity, false);
    }

    public void setPresenter(ReportPresenter presenter, Activity activity, boolean reCreate) {
        mReportTitle.postValue(presenter.Name);
        if (mConfiguration == null || reCreate) {
            SharedPreferences preferences = InMemorySharedPreferences.fromSharedPreferences(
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
            mConfiguration = new ReportConfiguration(preferences);
        }
    }

    public LiveData<List<? extends ChartItem>> data() {
        return mData;
    }

    public LiveData<String> totalValueText() {
        return mTotalValueText;
    }

    public LiveData<String> reportTitle() {
        return mReportTitle;
    }

    public LiveData<Integer> progress() {
        return mProgress;
    }

    public LiveData<ChartItem> selectedChartItem() {
        return selectedChartItemData;
    }

    void updateInternal() {
    }

    void updateTotalValueText(String value) {
        mTotalValueText.postValue(value);
    }

    @SuppressLint("StaticFieldLeak")
    class ReportUpdateTask extends AsyncTask<Void, Integer, Void> {

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            mProgress.postValue(0);
        }

        @Override
        protected Void doInBackground(Void... params) {
            updateInternal();
            return null;
        }

        @Override
        protected void onPostExecute(Void result) {
            super.onPostExecute(result);
            mProgress.postValue(null);
        }

        @Override
        protected void onCancelled() {
            super.onCancelled();
            mProgress.postValue(null);
        }
    }

    public void refresh() {
        new ReportUpdateTask().execute();
    }

    //Filters
    void applyAccountsFilter(StringBuilder query) {
        int[] accounts = mConfiguration.getAccounts();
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
                mConfiguration.getReceivers(),
                mConfiguration.considerEmptyReceiver(),
                "`Transaction`.ReceiverReceiverID"
        );
    }

    boolean applyCategoriesFilter(StringBuilder query, String table) {
        return applyListCondition(
                query,
                mConfiguration.getCategories(),
                mConfiguration.considerEmptyCategory(),
                "`" + table + "`.CategoryCategoryID"
        );
    }

    boolean applyProjectsFilter(StringBuilder query, String table) {
        return applyListCondition(
                query,
                mConfiguration.getProjects(),
                mConfiguration.considerEmptyProject(),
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
        ConfirmStatus status = mConfiguration.confirmation();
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
        calendar.setTime(mDatabase.getTransactionDao().getMinDate());
        DateTimeUtils.resetTime(calendar);
        dates[0] = calendar.getTime();

        calendar.setTime(dates[1] = mDatabase.getTransactionDao().getMaxDate());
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
        int currencyId = mConfiguration.getCurrencyId();
        return (currencyId > 0)
                ? mDatabase.getCurrencyDao().get(currencyId)
                : mDatabase.getCurrencyDao().getMainCurrency();
    }

    public ReportConfiguration getConfiguration() {
        return mConfiguration;
    }

    ReportDateRange getDefaultDateRange() {
        return ReportDateRange.Months3;
    }

    public ReportDateRange getDateRange() {
        return mConfiguration.getDateRange(getDefaultDateRange());
    }

    public void setDateRange(ReportDateRange value) {
        mConfiguration.setDateRange(value, getDefaultDateRange());
    }

    public void getDates(Date[] dates) {
        mConfiguration.getDateRange(dates, getDefaultDateRange());
    }

    private ReportFrequency getDefaultFrequency() {
        return ReportFrequency.Month;
    }

    public ReportFrequency getFrequency() {
        return mConfiguration.reportFrequency(getDefaultFrequency());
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
