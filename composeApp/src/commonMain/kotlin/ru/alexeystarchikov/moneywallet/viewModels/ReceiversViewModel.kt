package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.getClosestReceivers
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class ReceiversViewModel(
    private val database: IMoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    private val locationObserver: ru.alexeystarchikov.moneywallet.domain.LocationObserver
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val _useLocation = MutableStateFlow(false)

    val receivers = query
        .flatMapLatest {
            if (it.isBlank())
                database.receiverDao.all
            else
                database.receiverDao.getAll(it)
        }
        .map { list ->
            list.map {
                ReceiverUiModel.SimpleReceiverUiModel(it.id, it.name)
            }.toImmutableList<ReceiverUiModel>()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())

    val closestReceivers = query
        .filter { it.isBlank() }
        .flatMapLatest { _useLocation }
        .flatMapLatest { if (it) locationObserver.locations else flowOf(null) }
        .map { location ->
            if (location == null)
                return@map persistentListOf<ReceiverUiModel>()

            return@map database.receiverDao.getClosestReceivers(
                location.latitude,
                location.longitude
            )
                .map {
                    val distance = getDistanceInMeters(
                        it.latitude,
                        it.longitude,
                        location.latitude,
                        location.longitude
                    )
                    if (distance < 1200)
                        ReceiverUiModel.MDistancedReceiverUiModel(
                            it.id,
                            it.name ?: "",
                            distance.toInt()
                        )
                    else
                        ReceiverUiModel.KmDistancedReceiverUiModel(
                            it.id,
                            it.name ?: "",
                            distance / 1000.0
                        )
                }
                .toImmutableList()
        }

    fun setQuery(text: String) = query.update { text }

    fun add(name: String, description: String = "", onAdded: (Receiver) -> Unit) =
        viewModelScope.launch(Dispatchers.IO) {
            val receiver = Receiver(
                id = Uuid.new(),
                name = name,
                description = description.ifBlank { null }
            )
            database.receiverDao.add(receiver)
            GlobalBus.post(DataChangeNotification("Receiver", receiver))
            withContext(Dispatchers.Main) {
                onAdded(receiver)
            }
        }

    suspend fun getReceiver(id: Uuid) = database.receiverDao.get(id)

    fun update(id: Uuid, name: String, description: String) =
        viewModelScope.launch(Dispatchers.IO) {
            val receiver = Receiver(
                id = id,
                name = name,
                description = description.ifBlank { null }
            )
            database.receiverDao.update(receiver)
            GlobalBus.post(DataChangeNotification("Receiver", receiver))
        }

    fun delete(receiver: ReceiverUiModel) = viewModelScope.launch(Dispatchers.IO) {
        //Удаляем получателя из базы
        val entity = database.receiverDao.get(receiver.id) ?: return@launch
        database.receiverDao.delete(entity)
        GlobalBus.post(DataChangeNotification("Receiver", receiver))
    }

    val activateReceiverSearch = preferenceAccessor.activateReceiverSearchFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setUseLocation(value: Boolean) = _useLocation.update { value }

    private fun getDistanceInMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val r = 6371e3 // metres
        val f1 = lat1 * PI / 180.0 // φ, λ in radians
        val f2 = lat2 * PI / 180.0
        val df = (lat2 - lat1) * PI / 180.0
        val dl = (lon2 - lon1) * PI / 180.0
        val a = sin(df / 2) * sin(df / 2) +
                cos(f1) * cos(f2) *
                sin(dl / 2) * sin(dl / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c // in metres
    }

    init {
        locationObserver.checkLastKnowLocation = true
    }
}
