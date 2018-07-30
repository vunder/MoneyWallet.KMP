package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.arch.lifecycle.LiveData;
import android.arch.lifecycle.MutableLiveData;
import android.arch.lifecycle.ViewModel;

import java.util.List;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;

public abstract class CustomReportViewModel extends ViewModel {

    protected MoneyWalletDatabase mDatabase;
    protected MutableLiveData<List<ChartItem>> mData = new MutableLiveData<>();

    public CustomReportViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
    }

    public LiveData<List<ChartItem>> getData() {
        return mData;
    }

    public abstract void refresh();

}
