package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Receiver
import javax.inject.Inject

class ReceiversViewModel @Inject constructor(private val mDatabase: MoneyWalletDatabase) : ViewModel() {
    private val mReceivers: LiveData<List<Receiver>> = mDatabase.receiverDao.all

    fun receivers(): LiveData<List<Receiver>> {
        return mReceivers
    }

    fun add(name: String?) {
        mDatabase.receiverDao.add(Receiver(name!!))
    }

    fun delete(receiver: Receiver?) {
        //Удаляем получателя из базы
        mDatabase.receiverDao.delete(receiver!!)
    }
}
