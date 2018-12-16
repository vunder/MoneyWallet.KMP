package ru.alexeystarchikov.moneywallet.ViewModels;

import java.util.List;

import javax.inject.Inject;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Receiver;

public class ReceiversViewModel extends ViewModel {

    private MoneyWalletDatabase mDatabase;
    private LiveData<List<Receiver>> mReceivers;

    @Inject
    public ReceiversViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
        mReceivers = mDatabase.getReceiverDao().getAll();
    }

    public LiveData<List<Receiver>> receivers() {
        return mReceivers;
    }

    public void add(String name) {
        mDatabase.getReceiverDao().add(new Receiver(name));
    }

    public void delete(Receiver receiver) {
        //Сбрасываем получателя у платежей
        mDatabase.getTransactionDao().resetReceiver(receiver.getId());
        //Удаляем получателя из базы
        mDatabase.getReceiverDao().delete(receiver);
    }
}
