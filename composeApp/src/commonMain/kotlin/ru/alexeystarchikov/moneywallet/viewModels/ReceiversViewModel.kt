package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.application.ReceiverHierarchyService
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.getClosestReceivers
import ru.alexeystarchikov.moneywallet.dao.pojo.ReceiverWithLevel
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.helpers.ParentTree
import ru.alexeystarchikov.moneywallet.helpers.SearchErrorHandler
import ru.alexeystarchikov.moneywallet.helpers.buildFtsQuery
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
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
    private val hierarchyService: ReceiverHierarchyService,
    preferenceAccessor: TransactionPreferenceAccessor,
    private val locationObserver: ru.alexeystarchikov.moneywallet.domain.LocationObserver,
    crashLogger: CrashLogger
) : ViewModel() {
    data class UiState(
        val receivers: ImmutableList<ReceiverUiModel>,
        val closestReceivers: ImmutableList<ReceiverUiModel>,
        val activateReceiverSearch: Boolean,
        val allReceivers: ImmutableList<ReceiverUiModel> = persistentListOf()
    ) {
        companion object {
            val EMPTY = UiState(persistentListOf(), persistentListOf(), false)
        }
    }

    private val _query = MutableStateFlow("")
    private val _useLocation = MutableStateFlow(false)
    private val searchErrorHandler = SearchErrorHandler(crashLogger, "ReceiversViewModel.receivers")

    private val _receivers = _query
        .flatMapLatest { q ->
            val fts = buildFtsQuery(q)
            if (fts == null) database.receiverDao.getStructured()
            else combine(
                database.receiverDao.getStructured(),
                with(searchErrorHandler) {
                    database.receiverDao.getAll(fts).catchSearchErrors(emptyList())
                }
            ) { structured, matches ->
                ParentTree(structured, { it.id }, { it.parentId }).withAncestors(matches.map { it.id })
            }
        }
        .map { it.toUiModels() }

    private val _allReceivers = database.receiverDao.getStructured().map { it.toUiModels() }

    private fun List<ReceiverWithLevel>.toUiModels(): ImmutableList<ReceiverUiModel> =
            map {
                ReceiverUiModel.SimpleReceiverUiModel(
                    id = it.id,
                    name = it.name,
                    fullName = it.fullName ?: it.name,
                    parentId = it.parentId,
                    level = it.level
                )
            }.toImmutableList<ReceiverUiModel>()

    private val _closestReceivers = _query
        .flatMapLatest { query -> _useLocation.map { it && query.isBlank() } }
        .flatMapLatest { if (it) locationObserver.locations else flowOf(null) }
        .map { location ->
            if (location == null)
                return@map persistentListOf()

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
                            distance.toInt(),
                            it.fullName ?: it.name ?: ""
                        )
                    else
                        ReceiverUiModel.KmDistancedReceiverUiModel(
                            it.id,
                            it.name ?: "",
                            distance / 1000.0,
                            it.fullName ?: it.name ?: ""
                        )
                }
                .toImmutableList()
        }

    private val _activateReceiverSearch = preferenceAccessor.activateReceiverSearchFlow

    val uiState = combine(
        _receivers,
        _closestReceivers,
        _activateReceiverSearch,
        _allReceivers
    ) { receivers, closesReceivers, activateReceiverSearch, allReceivers ->
        UiState(receivers, closesReceivers, activateReceiverSearch, allReceivers)
    }

    fun setQuery(text: String) = _query.update { text }

    fun add(name: String, description: String = "", parentId: Uuid? = null, onAdded: (Receiver) -> Unit) =
        viewModelScope.launch(Dispatchers.IO) {
            val receiver = hierarchyService.add(name, description, parentId)
            GlobalBus.post(DataChangeNotification("Receiver", receiver))
            withContext(Dispatchers.Main) {
                onAdded(receiver)
            }
        }

    suspend fun getReceiver(id: Uuid) = database.receiverDao.get(id)

    fun update(id: Uuid, name: String, description: String, parentId: Uuid?) =
        viewModelScope.launch(Dispatchers.IO) {
            val receiver = hierarchyService.update(id, name, description, parentId)
            GlobalBus.post(DataChangeNotification("Receiver", receiver))
        }

    fun delete(receiver: ReceiverUiModel) = viewModelScope.launch(Dispatchers.IO) {
        if (hierarchyService.delete(receiver.id))
            GlobalBus.post(DataChangeNotification("Receiver", receiver))
    }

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
