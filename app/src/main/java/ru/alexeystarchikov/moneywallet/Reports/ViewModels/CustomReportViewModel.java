package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.app.Application;
import android.arch.lifecycle.AndroidViewModel;
import android.arch.lifecycle.LiveData;
import android.arch.lifecycle.MutableLiveData;
import android.arch.lifecycle.ViewModel;
import android.support.annotation.NonNull;

import java.util.List;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;

public class CustomReportViewModel extends ViewModel {

    protected MoneyWalletDatabase mDatabase;
    MutableLiveData<List<ChartItem>> mData = new MutableLiveData<>();
    MutableLiveData<String> mReportTitle = new MutableLiveData<>();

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

    public void refresh() {

    }

}
