package ru.alexeystarchikov.moneywallet.ViewModels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Split;

public class TransactionEditViewModel extends ViewModel {
    private MutableLiveData<Boolean> mEditModeData = new MutableLiveData<>();
    private MoneyWalletDatabase mDatabase;
    private List<Split> mSplits;

    @Inject
    TransactionEditViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
    }

    public void init(int transactionId, boolean isDuplicate, boolean isScheduledTransaction, boolean editAndExecute) {
        mEditModeData.postValue(transactionId > 0 && !isDuplicate && !editAndExecute);
    }

    public LiveData<Boolean> editMode() {
        return mEditModeData;
    }
}
