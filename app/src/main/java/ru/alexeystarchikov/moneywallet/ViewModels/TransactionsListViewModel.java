package ru.alexeystarchikov.moneywallet.ViewModels;

import javax.inject.Inject;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum;

public class TransactionsListViewModel extends ViewModel {

    @Inject
    TransactionsListViewModel() {
        mFilterLiveData.setValue(TransactionFilterModeEnum.None);
    }

    private MutableLiveData<TransactionFilterModeEnum> mFilterLiveData = new MutableLiveData<>();

    public void setFilter(TransactionFilterModeEnum value) {
        mFilterLiveData.postValue(value);
    }

    public LiveData<TransactionFilterModeEnum> filter() {
        return mFilterLiveData;
    }

}
