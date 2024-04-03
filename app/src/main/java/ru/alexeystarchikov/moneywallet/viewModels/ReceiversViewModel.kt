package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import javax.inject.Inject

@HiltViewModel
class ReceiversViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor
) : ViewModel() {
    private val query = MutableStateFlow("")

    val receivers: Flow<List<Receiver>>
        get() = query
            .flatMapLatest {
                if (it.isBlank())
                    mDatabase.receiverDao.all
                else
                    mDatabase.receiverDao.getAll(it)
            }

    fun setQuery(text: String) = query.update { text }

    fun add(name: String?) {
        val receiver = Receiver(name!!)
        mDatabase.receiverDao.add(receiver)
        GlobalBus.post(DataChangeNotification("Receiver", receiver))
    }

    fun delete(receiver: Receiver?) {
        //Удаляем получателя из базы
        mDatabase.receiverDao.delete(receiver!!)
        GlobalBus.post(DataChangeNotification("Receiver", receiver))
    }

    val activateReceiverSearch
        get() = preferenceAccessor.activateReceiverSearch
}
