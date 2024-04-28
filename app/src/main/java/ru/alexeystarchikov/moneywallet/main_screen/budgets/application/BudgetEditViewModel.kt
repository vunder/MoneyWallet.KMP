package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

import android.util.Log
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
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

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
    val type = savedStateHandle.getStateFlow("type", BudgetType.Monthly)
    fun setType(value: BudgetType) = savedStateHandle.set("type", value)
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
    fun isCategoriesEmpty() = savedStateHandle.get<List<UUID>>("categories")?.isEmpty() != false

    // Date range
    val dateStart = savedStateHandle.getStateFlow("date-start", 1)
    val dateEnd = savedStateHandle.getStateFlow("date-end", 31)
    val dateRangeText = combine(type, dateStart, dateEnd) { t, s, e ->
        var dateStart = s
        var dateEnd = e
        val dfs = DateFormatSymbols.getInstance(Locale.getDefault())
        when (t) {
            BudgetType.Weekly -> {
                dateStart = min(max(1, dateStart), 7)
                dateEnd = min(max(1, dateEnd), 7)
                val firstDayOfWeek = Calendar.getInstance(Locale.getDefault()).firstDayOfWeek
                val startWeekDayIndex = (dateStart - 1 + firstDayOfWeek - 1) % 7 + 1
                val endWeekDayIndex = (dateEnd - 1 + firstDayOfWeek - 1) % 7 + 1
                Log.d("budget", "weekdays=[${dfs.weekdays.joinToString(", ") { "\"$it\"" }}]")
                Log.d(
                    "budget",
                    "dateStart=$dateStart to $startWeekDayIndex; dateEnd=$dateEnd to $endWeekDayIndex"
                )
                String.format(
                    Locale.getDefault(),
                    "%s - %s",
                    dfs.weekdays[startWeekDayIndex],
                    dfs.weekdays[endWeekDayIndex]
                )
            }

            BudgetType.Monthly -> {
                dateStart = min(max(1, dateStart), 31)
                dateEnd = min(max(1, dateEnd), 31)
                String.format("%s - %s", dateStart.toString(), dateEnd.toString())
            }

            else -> { //if (mBudget.getType() == BudgetType.Yearly) {
                dateStart = min(max(1, dateStart), 12)
                dateEnd = min(max(1, dateEnd), 12)
                String.format(
                    Locale.getDefault(),
                    "%s - %s",
                    dfs.months[dateStart - 1],
                    dfs.months[dateEnd - 1]
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, "")
    fun setDateRange(start: Int, end: Int) {
        savedStateHandle.set("date-start", start)
        savedStateHandle.set("date-end", end)
    }

    // Projects
    val projectsText = combine(
        savedStateHandle.getStateFlow("null_project", true),
        savedStateHandle.getStateFlow<List<UUID>?>("projects", null)
    ) { nullProject, projects ->
        if (nullProject && projects == null)
            emptyList()
        else {
            val list = if (projects == null)
                database.projectDao.all()
            else {
                val set = projects.toSet()
                database.projectDao.all().filter { set.contains(it.id) }
            }
            (if (nullProject) listOf("<NULL_PROJECT>") else emptyList()) + list.map { it.fullName }
        }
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
    ) { nullReceiver, receivers ->
        if (nullReceiver && receivers == null)
            emptyList()
        else {
            val list = if (receivers == null)
                database.receiverDao.all()
            else {
                val set = receivers.toSet()
                database.receiverDao.all().filter { set.contains(it.id) }
            }
            (if (nullReceiver) listOf("<NULL_RECEIVER>") else emptyList()) + list.map { it.name }
        }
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
                    setType(budget.type)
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
