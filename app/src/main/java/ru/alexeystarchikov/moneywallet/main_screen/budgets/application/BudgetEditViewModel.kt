package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.BudgetType
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

@OptIn(SavedStateHandleSaveableApi::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class BudgetEditViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor
) : ViewModel() {
    private val _budgetIdFlow = MutableStateFlow(emptyGuid())

    fun setId(value: UUID) = _budgetIdFlow.update { value }

    var name by savedStateHandle.saveable { mutableStateOf("") }
    var type by savedStateHandle.saveable { mutableStateOf(BudgetType.Monthly) }
    val limit = savedStateHandle.getStateFlow("limit", BigDecimal.ZERO)
    fun getLimit(): BigDecimal = savedStateHandle.get<BigDecimal>("limit") ?: BigDecimal.ZERO
    fun setLimit(value: BigDecimal) = savedStateHandle.set("limit", value)
    val limitText = combine(
        database.currencyRepo.mainCurrency.onEach { it.setPreserveDecimals(preferenceAccessor.preserveDecimals) },
        savedStateHandle.getStateFlow("limit", BigDecimal.ZERO)
    ) { currency, amount ->
        currency.amountToText(amount)
    }.stateIn(viewModelScope, SharingStarted.Lazily, "")

    // Categories
    val categoriesText = savedStateHandle.getStateFlow<List<UUID>>("categories", emptyList())
        .map { it.toSet() }
        .flatMapLatest {
            database.categoryRepo.all.map { list -> list.filter { i -> it.contains(i.id) } }
        }
        .map { list -> list.map { it.fullName }.joinToString(", ") }
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    val sourceCategories = database.categoryDao.getStructured().map { it.toImmutableList() }
    fun getSelectedCategories() = savedStateHandle.get<List<UUID>>("categories") ?: emptyList()

    fun setSelectedCategories(value: List<UUID>) =
        savedStateHandle.set("categories", value)

    // Projects
    val projectsText = combine(
        savedStateHandle.getStateFlow("null_project", true),
        savedStateHandle.getStateFlow<List<UUID>?>("projects", null)
            .map { it?.toSet() }
            .flatMapLatest {
                database.projectRepo.all.map { list ->
                    list.filter { i ->
                        it == null || it.contains(
                            i.id
                        )
                    }
                }
            }
            .map { list -> list.map { it.fullName } }
    ) { nullProject, projects ->
        if (nullProject && projects.isEmpty())
            emptyList()
        else
            (if (nullProject) listOf("<NULL_PROJECT>") else emptyList()) + projects
    }
        .map { it.joinToString(", ") }
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    val sourceProjects = database.projectDao.getStructured().map { it.toImmutableList() }
    fun getNullProject() = savedStateHandle.get<Boolean>("null_project") ?: true
    fun getSelectedProjects(): List<UUID> {
        val list = savedStateHandle.get<List<UUID>?>("projects")
        return list ?: database.projectDao.all().map { it.id }
    }

    fun setSelectedProjects(canHasNull: Boolean, list: List<UUID>?) {
        savedStateHandle["null_project"] = canHasNull
        if (canHasNull && list == null) {
            savedStateHandle.remove<List<UUID>?>("projects")
        } else {
            savedStateHandle["projects"] = list
        }
    }

    // Accounts
    val accountsText = savedStateHandle.getStateFlow<List<UUID>>("accounts", emptyList())
        .map { it.toSet() }
        .flatMapLatest {
            database.accountRepo.all.map { list -> list.filter { i -> it.contains(i.id) } }
        }
        .map { list -> list.joinToString(", ") { it.name } }
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    val sourceAccounts = database.accountRepo.all.map { it.toImmutableList() }
    fun getSelectedAccounts(): List<UUID> {
        val list = savedStateHandle.get<List<UUID>>("accounts") ?: emptyList()
        return list.ifEmpty { database.accountDao.all().map { it.id } }
    }

    fun setSelectedAccounts(value: List<UUID>) {
        savedStateHandle["accounts"] =
            if (database.accountDao.all().size == value.size)
                emptyList()
            else
                value
    }

    // Receivers
    val receiversText = combine(
        savedStateHandle.getStateFlow("null_receiver", true),
        savedStateHandle.getStateFlow<List<UUID>?>("receivers", null)
            .map { it?.toSet() }
            .flatMapLatest {
                database.receiverDao.all.map { list ->
                    list.filter { i ->
                        it == null || it.contains(
                            i.id
                        )
                    }
                }
            }
            .map { list -> list.map { it.name } }
    ) { nullReceiver, receivers ->
        if (nullReceiver && receivers.isEmpty())
            emptyList()
        else
            (if (nullReceiver) listOf("<NULL_RECEIVER>") else emptyList()) + receivers
    }
        .map { it.joinToString(", ") }
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    val sourceReceivers = database.receiverDao.all.map { it.toImmutableList() }
    fun getNullReceiver() = savedStateHandle.get<Boolean>("null_receiver") ?: true
    fun getSelectedReceivers(): List<UUID> {
        val list = savedStateHandle.get<List<UUID>>("receivers") ?: emptyList()
        return list.ifEmpty { database.receiverDao.all().map { it.id } }
    }

    fun setSelectedReceivers(canHasNull: Boolean, list: List<UUID>?) {
        savedStateHandle["null_receiver"] = canHasNull
        if (canHasNull && list == null) {
            savedStateHandle.remove<List<UUID>?>("receivers")
        } else {
            savedStateHandle["receivers"] = list
        }
    }

    fun save() {
        //
    }

    init {
        viewModelScope.launch {
            _budgetIdFlow.collect {
                database.budgetDao.getLive(it).firstOrNull()?.let { budget ->
                    name = budget.name
                    type = budget.type
                    setLimit(budget.limit)
                }
                setSelectedCategories(database.budgetDao.getCategories(it).map { i -> i.id })
                val projectIds = database.budgetDao.getProjects(it).map { i -> i?.id }
                setSelectedProjects(projectIds.contains(null), projectIds.filterNotNull())
                val accountIds = database.budgetDao.getAccounts(it).map { i -> i.id }
                setSelectedAccounts(accountIds)
                val receiverIds = database.budgetDao.getReceivers(it).map { i -> i?.id }
                setSelectedReceivers(receiverIds.contains(null), receiverIds.filterNotNull())
            }
        }
    }
}
