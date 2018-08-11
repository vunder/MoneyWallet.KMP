package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.annotation.SuppressLint;
import android.arch.lifecycle.LiveData;
import android.arch.lifecycle.MutableLiveData;
import android.arch.lifecycle.ViewModel;
import android.os.AsyncTask;

import java.util.List;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;

public class CustomReportViewModel extends ViewModel {

    protected MoneyWalletDatabase mDatabase;
    MutableLiveData<List<ChartItem>> mData = new MutableLiveData<>();
    private MutableLiveData<String> mReportTitle = new MutableLiveData<>();
    MutableLiveData<Integer> mProgress = new MutableLiveData<>();

    @Inject
    public CustomReportViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
    }

    public void setPresenter(ReportPresenter presenter) {
        mReportTitle.postValue(presenter.Name);
    }

    public LiveData<List<ChartItem>> getData() {
        return mData;
    }

    public LiveData<String> reportTitle() {
        return mReportTitle;
    }

    public LiveData<Integer> progress() {
        return mProgress;
    }

    void updateInternal() {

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
    boolean applyAccountsFilter(StringBuilder query) {
        return false;
    }

    boolean applyReceiversFilter(StringBuilder query) {
        return false;
    }

    boolean applyCategoriesFilter(StringBuilder query) {
        return applyCategoriesFilter(query, "\"Transaction\".CategoryCategoryID");
    }

    boolean applyCategoriesFilter(StringBuilder query, String field) {
        return false;
    }

    boolean applyProjectsFilter(StringBuilder query) {
        return applyProjectsFilter(query, "\"Transaction\".ProjectProjectID");
    }

    boolean applyProjectsFilter(StringBuilder query, String field) {
        return false;
    }

    boolean applyConfirmationFilter(StringBuilder query) {
        return false;
    }

    //Settings
    public ReportSettings[] GetReportSettings() {
        return null;
    }

}
