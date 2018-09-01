package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.app.Application;
import android.arch.lifecycle.AndroidViewModel;
import android.arch.lifecycle.LiveData;
import android.arch.lifecycle.MutableLiveData;
import android.arch.lifecycle.ViewModel;
import android.content.Context;
import android.content.SharedPreferences;
import android.support.annotation.NonNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;

public class ReportsViewModel extends AndroidViewModel {

    private MutableLiveData<List<ReportPresenter>> mReports = new MutableLiveData<>();
    private MutableLiveData<ReportPresenter> mSelectedReport = new MutableLiveData<>();

    @Inject
    ReportsViewModel(@NonNull Application application) {
        super(application);

        List<ReportPresenter> standardPresenters = Arrays.asList(
                new ReportPresenter(
                        NetWorthViewModel.class,
                        getApplication().getResources().getString(R.string.report_net_worth),
                        getApplication().getResources().getString(R.string.report_net_worth_description)),
                new ReportPresenter(
                        AccountBalanceViewModel.class,
                        getApplication().getResources().getString(R.string.report_account_balance),
                        getApplication().getResources().getString(R.string.report_account_balance_description)),
//                new ReportPresenter(
//                        ProfitAndLossViewModel.class,
//                        getApplication().getResources().getString(R.string.report_profit_and_loss),
//                        getApplication().getResources().getString(R.string.report_profit_and_loss_description)),
//                new ReportPresenter(
//                        ProjectsViewModel.class,
//                        getApplication().getResources().getString(R.string.report_projects),
//                        getApplication().getResources().getString(R.string.report_projects_description)),
//                new ReportPresenter(
//                        IncomeCategoriesViewModel.class,
//                        getApplication().getResources().getString(R.string.report_income_categories),
//                        getApplication().getResources().getString(R.string.report_income_categories_description)),
//                new ReportPresenter(
//                        ExpenseCategoriesViewModel.class,
//                        getApplication().getResources().getString(R.string.report_expense_categories),
//                        getApplication().getResources().getString(R.string.report_expense_categories_description)),
//                new ReportPresenter(
//                        DynamicsInCategoriesViewModel.class,
//                        getApplication().getResources().getString(R.string.report_dynamics_in_categories),
//                        getApplication().getResources().getString(R.string.report_dynamics_in_categories_description)),
                new ReportPresenter(
                        DailyExpensesViewModels.class,
                        getApplication().getResources().getString(R.string.report_daily_expenses),
                        getApplication().getResources().getString(R.string.report_daily_expenses_description))
//                new ReportPresenter(
//                        ReceiversViewModel.class,
//                        getApplication().getResources().getString(R.string.report_receivers),
//                        getApplication().getResources().getString(R.string.report_receivers_description))
        );
        SharedPreferences preferences = application.getSharedPreferences("CustomReports", Context.MODE_PRIVATE);
        List<ReportPresenter> customPresenters = new ArrayList<>();
        for (int i = 0; i < preferences.getInt("Count", 0); ++i) {
            try {
                //noinspection unchecked
                customPresenters.add(new ReportPresenter(
                        Class.forName(preferences.getString(String.format(Locale.getDefault(), "Class%d", i), "")).asSubclass(CustomReportViewModel.class),
                        preferences.getString(String.format(Locale.getDefault(), "Name%d", i), null),
                        preferences.getString(String.format(Locale.getDefault(), "Description%d", i), null),
                        preferences.getString(String.format(Locale.getDefault(), "ConfigName%d", i), null)
                ));
            } catch (ClassNotFoundException e) {
                e.printStackTrace();
            }
        }
        List<ReportPresenter> presenters = new ArrayList<>();
        presenters.addAll(standardPresenters);
        presenters.addAll(customPresenters);
        mReports.postValue(presenters);
    }

    public LiveData<List<ReportPresenter>> getReports() {
        return mReports;
    }
    public LiveData<ReportPresenter> getSelectedReport() {
        return mSelectedReport;
    }

    public void selectReport(ReportPresenter selected) {
        mSelectedReport.postValue(selected);
    }

}
