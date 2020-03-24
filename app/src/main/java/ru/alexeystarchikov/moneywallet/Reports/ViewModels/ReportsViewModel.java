package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.inject.Inject;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class ReportsViewModel extends AndroidViewModel {

    private MutableLiveData<List<ReportPresenter>> mReportsData = new MutableLiveData<>();
    private MutableLiveData<ReportPresenter> mSelectedReport = new MutableLiveData<>();

    private List<ReportPresenter> mReports = new ArrayList<>();
    private List<ReportPresenter> mCustomReports = new ArrayList<>();

    @Inject
    ReportsViewModel(@NonNull Application application) {
        super(application);

        Activity activity = ((App) application).getActivity();
        if (activity != null) {
            List<ReportPresenter> standardPresenters = Arrays.asList(
                    new ReportPresenter(
                            NetWorthReportViewModel.class,
                            activity.getString(R.string.report_net_worth),
                            activity.getString(R.string.report_net_worth_description)),
                    new ReportPresenter(
                            AccountBalanceViewModel.class,
                            activity.getString(R.string.report_account_balance),
                            activity.getString(R.string.report_account_balance_description)),
                    new ReportPresenter(
                            ProfitAndLossReportViewModel.class,
                            activity.getString(R.string.report_profit_and_loss),
                            activity.getString(R.string.report_profit_and_loss_description)),
                    new ReportPresenter(
                            ProjectsReportViewModel.class,
                            activity.getString(R.string.report_projects),
                            activity.getString(R.string.report_projects_description)),
                    new ReportPresenter(
                            IncomeCategoriesReportReportViewModel.class,
                            activity.getString(R.string.report_income_categories),
                            activity.getString(R.string.report_income_categories_description)),
                    new ReportPresenter(
                            ExpenseCategoriesReportReportViewModel.class,
                            activity.getString(R.string.report_expense_categories),
                            activity.getString(R.string.report_expense_categories_description)),
//                new ReportPresenter(
//                        DynamicsInCategoriesViewModel.class,
//                        activity.getString(R.string.report_dynamics_in_categories),
//                        activity.getString(R.string.report_dynamics_in_categories_description)),
                    new ReportPresenter(
                            DailyExpensesReportViewModel.class,
                            activity.getString(R.string.report_daily_expenses),
                            activity.getString(R.string.report_daily_expenses_description)),
                    new ReportPresenter(
                            ReceiversReportViewModel.class,
                            activity.getString(R.string.report_receivers),
                            activity.getString(R.string.report_receivers_description))
            );
            SharedPreferences preferences = application.getSharedPreferences(PreferencesHelper.CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE);
            for (int i = 0; i < preferences.getInt("Count", 0); ++i) {
                try {
                    mCustomReports.add(new ReportPresenter(
                            Class.forName(Objects.requireNonNull(preferences.getString("Class" + i, ""))).asSubclass(CustomReportViewModel.class),
                            preferences.getString("Name" + i, null),
                            preferences.getString("Description" + i, null),
                            preferences.getString("ConfigName" + i, null)
                    ));
                } catch (ClassNotFoundException e) {
                    e.printStackTrace();
                }
            }
            mReports.addAll(standardPresenters);
            mReports.addAll(mCustomReports);
            mReportsData.postValue(mReports);
        }
    }

    public LiveData<List<ReportPresenter>> getReports() {
        return mReportsData;
    }

    public LiveData<ReportPresenter> getSelectedReport() {
        return mSelectedReport;
    }

    public void selectReport(ReportPresenter selected) {
        mSelectedReport.postValue(selected);
    }

    public void addCustomReport(ReportPresenter presenter) {
        mReports.add(mCustomReports.size(), presenter);
        mCustomReports.add(presenter);
        mReportsData.postValue(mReports);
    }

    public void deleteCustomReport(ReportPresenter presenter) {
        SharedPreferences preferences = getApplication().getSharedPreferences(PreferencesHelper.CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE);
        int oldCount = preferences.getInt("Count", 0);
        mCustomReports.remove(presenter);
        mReports.remove(presenter);
        for (int i = 0; i < mCustomReports.size(); ++i) {
            ReportPresenter p = mCustomReports.get(i);
            preferences.edit()
                    .putString(String.format(Locale.getDefault(), "Class%d", oldCount - 1), p.ReportType.getName())
                    .putString(String.format(Locale.getDefault(), "Name%d", oldCount - 1), p.Name)
                    .putString(String.format(Locale.getDefault(), "Description%d", oldCount - 1), p.Description)
                    .putString(String.format(Locale.getDefault(), "ConfigName%d", oldCount - 1), p.ConfigName)
                    .apply();
        }
        for (int i = mCustomReports.size(); i < oldCount; ++i) {
            preferences.edit()
                    .remove(String.format(Locale.getDefault(), "Class%d", i))
                    .remove(String.format(Locale.getDefault(), "Name%d", i))
                    .remove(String.format(Locale.getDefault(), "Description%d", i))
                    .remove(String.format(Locale.getDefault(), "ConfigName%d", i))
                    .apply();
        }
        String pn = String.format(
                "Report_%s_%s",
                this.getClass().getName(),
                presenter.ConfigName
        );
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            getApplication().deleteSharedPreferences(pn);
        } else {
            getApplication().getSharedPreferences(pn, Context.MODE_PRIVATE).edit().clear().apply();
        }

        mReportsData.postValue(mReports);
    }
}
