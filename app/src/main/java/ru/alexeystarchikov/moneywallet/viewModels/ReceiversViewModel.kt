package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.*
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
    private val query = MutableStateFlow("")

    val receivers: Flow<List<Receiver>>
        get() = query
            .flatMapLatest {
                if (it.isBlank())
                    mDatabase.receiverDao.all
                else
                    mDatabase.receiverDao.getAllFlow(it)
            }

    suspend fun setQuery(text: String) {
        query.emit(text)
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
