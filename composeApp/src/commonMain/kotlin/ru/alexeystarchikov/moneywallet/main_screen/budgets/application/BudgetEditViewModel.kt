package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.convertToString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetEditError
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetAccount
import ru.alexeystarchikov.moneywallet.models.BudgetCategory
import ru.alexeystarchikov.moneywallet.models.BudgetProject
import ru.alexeystarchikov.moneywallet.models.BudgetReceiver
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import java.math.BigDecimal
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetEditViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor
) : ViewModel() {
    private val _budgetIdFlow = savedStateHandle.getStateFlow("budgetId", emptyGuid().asString())

    val isNewBudget = _budgetIdFlow.map { it.isEmpty() }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    val name = savedStateHandle.getStateFlow("name", "")
    fun setName(value: String) {
        savedStateHandle["name"] = value
    }

    val type = savedStateHandle.getStateFlow("type", BudgetType.Monthly.name)
        .map { BudgetType.valueOf(it) }

    fun setType(value: BudgetType) {
        savedStateHandle["type"] = value.name
        if (savedStateHandle.contains("date-start") || savedStateHandle.contains("date-end")) {
            val startValue = when (value) {
                BudgetType.Weekly -> min(max(1, dateStart.value), 7)
                BudgetType.Monthly -> min(max(1, dateStart.value), 31)
                BudgetType.Yearly -> min(max(1, dateStart.value), 12)
            }
            val endValue = when (value) {
                BudgetType.Weekly -> min(max(1, dateEnd.value), 7)
                BudgetType.Monthly -> min(max(1, dateEnd.value), 31)
                BudgetType.Yearly -> min(max(1, dateEnd.value), 12)
            }
            setDateRange(startValue, endValue)
        }
    }

    fun setLimit(value: BigDecimal) = savedStateHandle.set("limit", value.convertToString())
    val limitText = combine(
        database.currencyRepo.mainCurrency.flatMapLatest { currency ->
            preferenceAccessor.preserveDecimalsFlow.map {
                currency.setPreserveDecimals(it)
                currency
            }
        },
        savedStateHandle.getStateFlow("limit", BigDecimal.ZERO.convertToString())
            .map { it.convertToBigDecimal() }
    ) { currency, amount ->
        currency.amountToText(amount)
    }.stateIn(viewModelScope, SharingStarted.Lazily, "")

    // Categories
    val categoriesText = savedStateHandle.getStateFlow<List<String>>("categories", emptyList())
        .map { it.map { x -> x.toUUID() }.toSet() }
        .flatMapLatest {
            database.categoryRepo.all.map { list -> list.filter { i -> it.contains(i.id) } }
        }
        .map { list -> list.map { it.fullName }.joinToString(", ") }
        .stateIn(viewModelScope, SharingStarted.Lazily, "")
    val sourceCategories = database.categoryDao.getStructured().map { it.toImmutableList() }
    fun getSelectedCategories(): List<Uuid> =
        (savedStateHandle.get<List<String>>("categories") ?: emptyList()).map { it.toUUID() }

    fun setSelectedCategories(value: List<Uuid>) =
        savedStateHandle.set("categories", value.map { it.asString() })

    // Date range
    val dateStart = savedStateHandle.getStateFlow("date-start", 1)
    val dateEnd = savedStateHandle.getStateFlow("date-end", 31)
    val dateRangeText =
        combine(type, dateStart, dateEnd) { t, s, e ->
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
                    Log.d(
                        "budget",
                        "weekdays=[${dfs.weekdays.joinToString(", ") { "\"$it\"" }}]"
                    )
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
        savedStateHandle["date-start"] = start
        savedStateHandle["date-end"] = end
    }

    // Projects
    val projectsText = combine(
        savedStateHandle.getStateFlow("null_project", true),
        savedStateHandle.getStateFlow<List<String>?>("projects", null)
            .map { it?.map { x -> x.toUUID() } }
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

    private suspend fun getSelectedProjects(): List<Uuid> {
        val list = savedStateHandle.get<List<String>?>("projects") ?: emptyList()
        return list.map { it.toUUID() }.ifEmpty { database.projectDao.all().map { it.id } }
    }

    val selectedProjects =
        savedStateHandle.getStateFlow<List<String>?>("projects", null)
            .map { it?.map { x -> x.toUUID() } }
            .map { list ->
                (list ?: emptyList()).ifEmpty { database.projectDao.all().map { x -> x.id } }
            }

    fun setSelectedProjects(canHasNull: Boolean, list: List<Uuid>?) {
        savedStateHandle["null_project"] = canHasNull
        savedStateHandle["projects"] = list?.map { it.asString() }
    }

    // Accounts
    val accountsText = savedStateHandle.getStateFlow<List<String>>("accounts", emptyList())
        .map { it.map { x -> x.toUUID() }.toSet() }
        .flatMapLatest {
            database.accountRepo.all.map { list -> list.filter { i -> it.contains(i.id) } }
        }
        .map { list -> list.joinToString(", ") { it.name } }
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    val sourceAccounts = database.accountRepo.all.map { it.toImmutableList() }

    private suspend fun getSelectedAccounts(): List<Uuid> {
        val list = savedStateHandle.get<List<String>>("accounts") ?: emptyList()
        return list.map { it.toUUID() }.ifEmpty { database.accountDao.all().map { it.id } }
    }

    val selectedAccounts =
        savedStateHandle.getStateFlow<List<String>?>("accounts", null)
            .map { it?.map { x -> x.toUUID() } }
            .map { it ?: database.accountDao.all().map { x -> x.id } }

    fun setSelectedAccounts(value: List<Uuid>?) {
        savedStateHandle["accounts"] = value?.map { it.asString() }
    }

    // Receivers
    val receiversText = combine(
        savedStateHandle.getStateFlow("null_receiver", true),
        savedStateHandle.getStateFlow<List<String>?>("receivers", null)
            .map { it?.map { x -> x.toUUID() } }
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

    private suspend fun getSelectedReceivers(): List<Uuid> {
        val list = savedStateHandle.get<List<String>>("receivers") ?: emptyList()
        return list.map { it.toUUID() }.ifEmpty { database.receiverDao.all().map { it.id } }
    }

    val selectedReceivers =
        savedStateHandle.getStateFlow<List<String>?>("receivers", null)
            .map { it?.map { x -> x.toUUID() } }
            .map { list ->
                (list ?: emptyList()).ifEmpty { database.receiverDao.all().map { it.id } }
            }

    fun setSelectedReceivers(canHasNull: Boolean, list: List<Uuid>?) {
        savedStateHandle["null_receiver"] = canHasNull
        savedStateHandle["receivers"] = list?.map { it.asString() }
    }

    private val _tags = savedStateHandle.getStateFlow("tags", emptyList<String>())
    val tags = _tags.map { it.toImmutableList() }
    val allTags = database.tagDao.allTagsFlow.map { it.toImmutableList() }

    fun addTag(value: String) {
        savedStateHandle["tags"] = _tags.value + listOf(value)
    }

    fun removeTag(value: String) {
        savedStateHandle["tags"] = _tags.value - setOf(value)
    }

    private val _saveErrorChannel = Channel<BudgetEditError>()
    val saveError = _saveErrorChannel.receiveAsFlow()

    fun save(onSave: () -> Unit) = viewModelScope.launch(Dispatchers.IO + SupervisorJob()) {
        if (name.value.isEmpty()) {
            _saveErrorChannel.send(BudgetEditError.EmptyName)
            return@launch
        } else if (savedStateHandle.get<List<String>>("categories")?.isEmpty() != false) {
            _saveErrorChannel.send(BudgetEditError.NoCategories)
            return@launch
        }
//        _saveErrorChannel.send(BudgetEditError.NoError)

        var needsUpdate: Boolean
        val budget = if (_budgetIdFlow.value.isEmpty())
            Budget()
        else
            database.budgetDao.getLive(_budgetIdFlow.value.toUUID()).first()!!

        budget.name = savedStateHandle["name"]!!
        needsUpdate = budget.type.name != savedStateHandle.get<String>("type")!!
        budget.type = BudgetType.valueOf(savedStateHandle.get<String>("type")!!)
        budget.limit = savedStateHandle.get<String>("limit")!!.convertToBigDecimal()
        budget.startDate = savedStateHandle["date-start"]
        budget.endDate = savedStateHandle["date-end"]

        if (budget.id.isEmpty()) {
            database.budgetDao.addBudget(budget.apply { this.id = Uuid.new() })
            for (category in getSelectedCategories()) {
                val budgetCategory =
                    BudgetCategory(id = Uuid.new(), categoryId = category, budgetId = budget.id)
                database.budgetDao.addBudgetCategory(budgetCategory)
            }
            val accountsToAdd =
                (savedStateHandle.get<List<String>>("accounts") ?: emptyList()).map { it.toUUID() }
            for (account in accountsToAdd) {
                val budgetAccount =
                    BudgetAccount(id = Uuid.new(), accountId = account, budgetId = budget.id)
                database.budgetDao.addBudgetAccount(budgetAccount)
            }
            val projectsToAdd =
                (savedStateHandle.get<List<String>?>("projects") ?: emptyList()).map { it.toUUID() }
            for (project in projectsToAdd) {
                val budgetProject = BudgetProject(
                    id = Uuid.new(),
                    budgetId = budget.id,
                    projectId = project
                )
                database.budgetDao.addBudgetProject(budgetProject)
            }
            if (this@BudgetEditViewModel.getNullProject()) {
                database.budgetDao.addBudgetProject(
                    BudgetProject(
                        id = Uuid.new(),
                        budgetId = budget.id,
                        projectId = null
                    )
                )
            }
            val receiverToAdd =
                (savedStateHandle.get<List<String>?>("projects") ?: emptyList()).map { it.toUUID() }
            for (receiver in receiverToAdd) {
                val budgetReceiver = BudgetReceiver(
                    id = Uuid.new(),
                    budgetId = budget.id,
                    receiverId = receiver
                )
                database.budgetDao.addBudgetReceiver(budgetReceiver)
            }
            if (this@BudgetEditViewModel.getNullReceiver()) {
                database.budgetDao.addBudgetReceiver(
                    BudgetReceiver(
                        id = Uuid.new(),
                        budgetId = budget.id,
                        receiverId = null
                    )
                )
            }

            needsUpdate = true
        } else {
            database.budgetDao.update(budget)

            //Checking categoriesTree to remove
            var currentBudgetCategories = database.budgetDao.getCategories(budget.id)
            for (category in currentBudgetCategories) {
                if (!getSelectedCategories().contains(category.id)) {
                    database.budgetDao.removeCategory(budget.id, category.id)
                    needsUpdate = true
                }
            }
            //Checking categoriesTree to add
            currentBudgetCategories = database.budgetDao.getCategories(budget.id)
            for (category in getSelectedCategories()) {
                if (currentBudgetCategories.find { it.id == category } == null) {
                    val budgetCategory =
                        BudgetCategory(id = Uuid.new(), categoryId = category, budgetId = budget.id)
                    database.budgetDao.addBudgetCategory(budgetCategory)
                    needsUpdate = true
                }
            }

            //Checking accounts to remove
            val currentBudgetAccounts = database.budgetDao.getAccounts(budget.id)
            val selectedAccounts = getSelectedAccounts()
            for (account in currentBudgetAccounts) {
                if (!selectedAccounts.contains(account.id)) {
                    database.budgetDao.removeAccount(budget.id, account.id)
                    needsUpdate = true
                }
            }
            //Checking accounts to add
            for (account in selectedAccounts) {
                if (currentBudgetAccounts.find { it.id == account } == null) {
                    val budgetAccount =
                        BudgetAccount(id = Uuid.new(), accountId = account, budgetId = budget.id)
                    database.budgetDao.addBudgetAccount(budgetAccount)
                    needsUpdate = true
                }
            }

            //Checking projects to remove
            val currentBudgetProjects: MutableList<Project?> =
                database.budgetDao.getProjects(budget.id).toMutableList()
            if (database.budgetDao.hasNullProject(budget.id)) {
                currentBudgetProjects.add(null)
            }
            val selectedProjects = getSelectedProjects()
            for (project in currentBudgetProjects.filterNotNull()) {
                if (!selectedProjects.contains(project.id)) {
                    database.budgetDao.removeProject(budget.id, project.id)
                    needsUpdate = true
                }
            }
            if (currentBudgetProjects.contains(null) && !getNullProject()) {
                database.budgetDao.removeEmptyProject(budget.id)
                needsUpdate = true
            }
            //Checking projects to add
            for (projectId in selectedProjects) {
                if (currentBudgetProjects.find { it?.id == projectId } == null) {
                    val budgetProject =
                        BudgetProject(id = Uuid.new(), projectId = projectId, budgetId = budget.id)
                    database.budgetDao.addBudgetProject(budgetProject)
                    needsUpdate = true
                }
            }
            if (!currentBudgetProjects.contains(null) && getNullProject()) {
                database.budgetDao.addBudgetProject(
                    BudgetProject(
                        id = Uuid.new(),
                        budgetId = budget.id,
                        projectId = null
                    )
                )
            }

            //Checking receivers to remove
            val currentBudgetReceivers: MutableList<Receiver?> =
                database.budgetDao.getReceivers(budget.id).toMutableList()
            if (database.budgetDao.hasNullReceiver(budget.id)) {
                currentBudgetReceivers.add(null)
            }
            val selectedReceivers = getSelectedReceivers()
            for (receiver in currentBudgetReceivers.filterNotNull()) {
                if (!selectedReceivers.contains(receiver.id)) {
                    database.budgetDao.removeReceiver(budget.id, receiver.id)
                    needsUpdate = true
                }
            }
            if (currentBudgetReceivers.contains(null) && !getNullReceiver()) {
                database.budgetDao.removeEmptyReceiver(budget.id)
                needsUpdate = true
            }
            //Checking receivers to add
            for (receiver in selectedReceivers) {
                if (currentBudgetReceivers.find { it?.id == receiver } == null) {
                    val budgetReceiver =
                        BudgetReceiver(id = Uuid.new(), receiverId = receiver, budgetId = budget.id)
                    database.budgetDao.addBudgetReceiver(budgetReceiver)
                    needsUpdate = true
                }
            }
            if (!currentBudgetReceivers.contains(null) && getNullReceiver()) {
                database.budgetDao.addBudgetReceiver(
                    BudgetReceiver(
                        id = Uuid.new(),
                        budgetId = budget.id,
                        receiverId = null
                    )
                )
            }
        }

        processTags(budget.id)

        if (needsUpdate) {
            budget.balance =
                ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper.getBudgetBalance(
                    budget,
                    database,
                    currentLocalDateTime()
                )
            budget.lastUpdate = currentLocalDateTime()
            database.budgetDao.update(budget)
        }
        GlobalBus.post(DataChangeNotification("Budget", budget))

        onSave()
    }

    private suspend fun processTags(budgetId: Uuid) {
        val tagsToSave: Set<String> = HashSet(_tags.value)
        val currentTags = database.budgetDao.getTags(budgetId)
        //Removing tags
        for (tag in currentTags) {
            if (!tagsToSave.contains(tag)) {
                database.budgetDao.removeTag(budgetId, tag)
            }
        }
        //Adding new tags
        val allTags = database.tagDao.allTagsFlow.first()
        for (tag in tagsToSave) {
            if (!currentTags.contains(tag)) {
                if (!allTags.contains(tag)) database.tagDao.add(Tag(tag))
                database.budgetDao.addTag(Uuid.new(), budgetId, tag)
            }
        }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _budgetIdFlow.map { it.toUUID() }.collect {
                database.budgetDao.getLive(it).firstOrNull()?.let { budget ->
                    setName(budget.name)
                    setType(budget.type)
                    setLimit(budget.limit)

                    setSelectedCategories(database.budgetDao.getCategories(it).map { i -> i.id })
                    val projectIds = database.budgetDao.getProjects(it).map { i -> i.id }
                    setSelectedProjects(database.budgetDao.hasNullProject(it), projectIds)
                    val accountIds = database.budgetDao.getAccounts(it).map { i -> i.id }
                    setSelectedAccounts(accountIds)
                    val receiverIds = database.budgetDao.getReceivers(it).map { i -> i.id }
                    setSelectedReceivers(database.budgetDao.hasNullReceiver(it), receiverIds)
                    savedStateHandle["tags"] = database.budgetDao.getTags(it)
                }
            }
        }
    }
}