package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import javax.inject.Inject

class ReceiversViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase,
    private val eventBus: EventBus
) : ViewModel() {
    private val mReceivers: LiveData<List<Receiver>> = mDatabase.receiverDao.all

    fun receivers(): LiveData<List<Receiver>> {
        return mReceivers
    }

    fun add(name: String?) {
        val receiver = Receiver(name!!)
        mDatabase.receiverDao.add(receiver)
        eventBus.publish(
            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
            DataChangeNotification("Receiver", receiver)
        )
    }

    fun delete(receiver: Receiver?) {
        //Удаляем получателя из базы
        mDatabase.receiverDao.delete(receiver!!)
        eventBus.publish(
            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
            DataChangeNotification("Receiver", receiver)
        )
    }
}
