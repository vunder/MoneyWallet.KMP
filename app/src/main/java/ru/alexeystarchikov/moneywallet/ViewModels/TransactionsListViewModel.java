package ru.alexeystarchikov.moneywallet.ViewModels;

import javax.inject.Inject;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import ru.alexeystarchikov.moneywallet.Models.TransactionFilterModeEnum;

public class TransactionsListViewModel extends ViewModel {

    @Inject
    TransactionsListViewModel() {
        mFilterLiveData.setValue(TransactionFilterModeEnum.None);
    }

    private TransactionFilterModeEnum mFilter;
    private MutableLiveData<TransactionFilterModeEnum> mFilterLiveData = new MutableLiveData<>();

    public void setFilter(TransactionFilterModeEnum value) {
        mFilter = value;
        mFilterLiveData.postValue(value);
    }

    public LiveData<TransactionFilterModeEnum> filter() {
        return mFilterLiveData;
    }

}
