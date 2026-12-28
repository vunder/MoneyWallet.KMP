package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.application.observeAccountPickerItems
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.saveBudgetCreated
import ru.alexeystarchikov.moneywallet.dao.saveBudgetUpdated
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.normalizeWeekday
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.helpers.weekdayName
import ru.alexeystarchikov.moneywallet.helpers.weekdaysFrom
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetEditError
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetAccount
import ru.alexeystarchikov.moneywallet.models.BudgetCategory
import ru.alexeystarchikov.moneywallet.models.BudgetProject
import ru.alexeystarchikov.moneywallet.models.BudgetReceiver
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.math.max
import kotlin.math.min
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetEditViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val database: IMoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    private val platform: Platform
) : ViewModel() {
    private val _budgetIdFlow = savedStateHandle.getStateFlow("budgetId", emptyGuid().asString())

    val isNewBudget = _budgetIdFlow
        .map { it.toUUID().isEmpty() }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    val name = savedStateHandle.getStateFlow("name", "")
    fun setName(value: String) {
        savedStateHandle["name"] = value
    }

    val type = savedStateHandle.getStateFlow("type", BudgetType.Monthly.name)
        .map { BudgetType.valueOf(it) }

    fun setType(value: BudgetType) {
        val previous = savedStateHandle.get<String>("type")
        savedStateHandle["type"] = value.name
        when {
            // Days of week and days of month or months can't be converted to each other
            value == BudgetType.Weekly -> if (previous != BudgetType.Weekly.name) {
                val week = weekdaysFrom(platform.firstDayOfWeek)
                setDateRange(week.first(), week.last())
            }

            previous == BudgetType.Weekly.name ->
                setDateRange(1, if (value == BudgetType.Yearly) 12 else 31)

            value != BudgetType.OneTime ->
                setDateRange(value.coerceDate(dateStart.value), value.coerceDate(dateEnd.value))
        }
    }

    private fun BudgetType.coerceDate(value: Int) = when (this) {
        BudgetType.Weekly -> normalizeWeekday(value)
        BudgetType.Monthly -> value.coerceIn(1, 31)
        BudgetType.Yearly -> value.coerceIn(1, 12)
        BudgetType.OneTime -> value
    }

    fun getLimit() =
        savedStateHandle.get<String>("limit")?.convertToBigDecimal() ?: BigDecimal.zero()

    fun setLimit(value: BigDecimal) = savedStateHandle.set("limit", value.convertToString())
    val limitText = combine(
        database.currencyRepo.mainCurrency,
        preferenceAccessor.preserveDecimalsFlow,
        savedStateHandle.getStateFlow("limit", BigDecimal.ZERO.convertToString())
            .map { it.convertToBigDecimal() }
    ) { currency, preserveDecimals, amount ->
        amount.formatWith(platform, currency, preserveDecimals)
    }.stateIn(viewModelScope, SharingStarted.Lazily, "")

    // Categories
    val categoriesText = savedStateHandle.getStateFlow("categories", "")
        .map { it.split(',') }
        .map {
            it
                .filter { x -> x.isNotEmpty() }
                .map { x -> x.toUUID() }
                .toSet()
        }
        .flatMapLatest {
            database.categoryRepo.all.map { list -> list.filter { i -> it.contains(i.id) } }
        }
        .map { list -> list.joinToString(", ") { it.fullName ?: "" } }
        .stateIn(viewModelScope, SharingStarted.Lazily, "")
    val sourceCategories = database.categoryDao.getStructured().map { it.toImmutableList() }
    fun getSelectedCategories(): List<Uuid> =
        (savedStateHandle.get<String>("categories") ?: "")
            .split(',')
            .filter { it.isNotEmpty() }
            .map { it.toUUID() }

    fun setSelectedCategories(value: List<Uuid>) =
        savedStateHandle.set("categories", value.joinToString(",") { it.asString() })

    // Date range
    val dateStart = savedStateHandle.getStateFlow("date-start", 1)
    val dateEnd = savedStateHandle.getStateFlow("date-end", 31)
    val dateRangeText =
        combine(type, dateStart, dateEnd) { t, s, e ->
            var dateStart = s
            var dateEnd = e
            when (t) {
                BudgetType.Weekly -> {
                    val weekNames = platform.getWeekNames()
                    "${weekNames.weekdayName(dateStart)} - ${weekNames.weekdayName(dateEnd)}"
                }

                BudgetType.Monthly -> {
                    dateStart = min(max(1, dateStart), 31)
                    dateEnd = min(max(1, dateEnd), 31)
                    "$dateStart - $dateEnd"
                }

                BudgetType.OneTime -> ""

                else -> { //if (mBudget.getType() == BudgetType.Yearly) {
                    val monthNames = platform.getMonthNames()
                    dateStart = min(max(1, dateStart), 12)
                    dateEnd = min(max(1, dateEnd), 12)
                    "${monthNames[dateStart - 1]} - ${monthNames[dateEnd - 1]}"
                }
            }
        }

    fun setDateRange(start: Int, end: Int) {
        savedStateHandle["date-start"] = start
        savedStateHandle["date-end"] = end
    }

    // One-time budget period, end date is inclusive
    val periodStart = savedStateHandle.getStateFlow("period-start", today().toString())
        .map { LocalDate.parse(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, today())
    val periodEnd = savedStateHandle.getStateFlow("period-end", today().toString())
        .map { LocalDate.parse(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, today())

    fun setPeriodStart(value: LocalDate) {
        savedStateHandle["period-start"] = value.toString()
    }

    fun setPeriodEnd(value: LocalDate) {
        savedStateHandle["period-end"] = value.toString()
    }

    private fun today() = currentLocalDateTime().date

    // Projects
    val projectsText = combine(
        savedStateHandle.getStateFlow("null_project", true),
        savedStateHandle.getStateFlow<String?>("projects", null)
            .map { it?.split(',') }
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

    private fun getSelectedProjects(): List<Uuid> {
        val value = savedStateHandle["projects"] ?: ""
        return value.split(',')
            .filter { it.isNotBlank() }
            .map { it.toUUID() }
    }

    val selectedProjects =
        savedStateHandle.getStateFlow<String?>("projects", null)
            .map { it?.split(',') }
            .map { it?.map { x -> x.toUUID() } }
            .map { list -> list ?: emptyList() }

    fun setSelectedProjects(canHasNull: Boolean, list: List<Uuid>?) {
        savedStateHandle["null_project"] = canHasNull
        savedStateHandle["projects"] = list?.ifEmpty { null }?.joinToString(",") { it.asString() }
    }

    // Accounts
    val accountsText = savedStateHandle.getStateFlow<String?>("accounts", null)
        .map { it?.split(',')?.filter { x -> x.isNotBlank() } }
        .map { it?.map { x -> x.toUUID() }?.toSet() ?: emptySet() }
        .flatMapLatest { items ->
            database.accountRepo.all.map { list -> list.filter { i -> items.contains(i.id) } }
        }
        .map { list -> list.joinToString(", ") { it.name } }
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    val accountPickerItems =
        database.observeAccountPickerItems(platform, preferenceAccessor.preserveDecimalsFlow)

    private fun getSelectedAccounts(): List<Uuid> {
        val value = savedStateHandle["accounts"] ?: ""
        return value.split(',')
            .filter { it.isNotBlank() }
            .map { it.toUUID() }
    }

    /** Nothing saved means any account, so all of them are selected. */
    val selectedAccounts = combine(
        savedStateHandle.getStateFlow<String?>("accounts", null)
            .map { it?.split(',')?.map { x -> x.toUUID() } },
        database.accountRepo.all
    ) { selected, accounts -> selected ?: accounts.map { it.id } }

    fun setSelectedAccounts(value: List<Uuid>?) {
        val x = value?.ifEmpty { null }?.joinToString(",") { it.asString() }
        savedStateHandle["accounts"] = x
    }

    // Receivers
    val receiversText = combine(
        savedStateHandle.getStateFlow("null_receiver", true),
        savedStateHandle.getStateFlow<String?>("receivers", null)
            .map { it?.split(',') }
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
            (if (nullReceiver) listOf("<NULL_RECEIVER>") else emptyList()) + list.map { it.fullName }
        }
    }
        .map { it.joinToString(", ") }
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    val sourceReceivers = database.receiverDao.getStructured().map { it.toImmutableList() }
    fun getNullReceiver() = savedStateHandle.get<Boolean>("null_receiver") ?: true

    private fun getSelectedReceivers(): List<Uuid> {
        val value = savedStateHandle["receivers"] ?: ""
        return value.split(',')
            .filter { it.isNotBlank() }
            .map { it.toUUID() }
    }

    val selectedReceivers =
        savedStateHandle.getStateFlow<String?>("receivers", null)
            .map { it?.split(',') }
            .map { it?.map { x -> x.toUUID() } }
            .map { list -> list?.toImmutableList() ?: persistentListOf() }

    fun setSelectedReceivers(canHasNull: Boolean, list: List<Uuid>?) {
        savedStateHandle["null_receiver"] = canHasNull
        savedStateHandle["receivers"] = list?.ifEmpty { null }?.joinToString(",") { it.asString() }
    }

    private val _tags = savedStateHandle.getStateFlow("tags", "")
    val tags = _tags
        .map { it.split(',').filter { x -> x.isNotBlank() } }
        .map { it.toImmutableList() }
    val allTags = database.tagDao.allTagsFlow.map { it.toImmutableList() }

    fun addTag(value: String) {
        savedStateHandle["tags"] =
            (_tags.value.split(',').filter { it.isNotBlank() } + listOf(value)).joinToString(",")
    }

    fun removeTag(value: String) {
        savedStateHandle["tags"] =
            (_tags.value.split(',').filter { it.isNotBlank() } - setOf(value)).joinToString(",")
    }

    private val _saveErrorChannel = Channel<BudgetEditError>()
    val saveError = _saveErrorChannel.receiveAsFlow()

    fun save(onSave: () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val isOneTime = savedStateHandle.get<String>("type") == BudgetType.OneTime.name
        if (name.value.isEmpty()) {
            _saveErrorChannel.send(BudgetEditError.EmptyName)
            return@launch
        } else if (!isOneTime && savedStateHandle.get<String>("categories")?.isEmpty() != false) {
            _saveErrorChannel.send(BudgetEditError.NoCategories)
            return@launch
        } else if (isOneTime && (periodEnd.value < periodStart.value
                    || (isNewBudget.value && periodEnd.value < today()))
        ) {
            _saveErrorChannel.send(BudgetEditError.InvalidPeriod)
            return@launch
        }
//        _saveErrorChannel.send(BudgetEditError.NoError)

        var needsUpdate: Boolean
        val budget = _budgetIdFlow.value.toUUID().let { idValue ->
            if (idValue.isEmpty())
                Budget()
            else
                database.budgetDao.getLive(idValue).first()!!
        }

        budget.name = savedStateHandle["name"]!!
        val startDate: Int? = if (isOneTime) null else savedStateHandle["date-start"]
        val endDate: Int? = if (isOneTime) null else savedStateHandle["date-end"]
        val periodStart = if (isOneTime) this@BudgetEditViewModel.periodStart.value.atTime(0, 0) else null
        val periodEnd =
            if (isOneTime) this@BudgetEditViewModel.periodEnd.value.plus(1, DateTimeUnit.DAY).atTime(0, 0) else null
        needsUpdate = budget.type.name != savedStateHandle.get<String>("type")!!
                || budget.startDate != startDate
                || budget.endDate != endDate
                || budget.periodStart != periodStart
                || budget.periodEnd != periodEnd
        budget.type = BudgetType.valueOf(savedStateHandle.get<String>("type")!!)
        budget.limit = savedStateHandle.get<String>("limit")!!.convertToBigDecimal()
        budget.startDate = startDate
        budget.endDate = endDate
        budget.periodStart = periodStart
        budget.periodEnd = periodEnd

        val shouldCreateBudget = budget.id.isEmpty()
        if (shouldCreateBudget) {
            database.budgetDao.addBudget(budget.apply { this.id = Uuid.new() })
            for (category in getSelectedCategories()) {
                val budgetCategory =
                    BudgetCategory(id = Uuid.new(), categoryId = category, budgetId = budget.id)
                database.budgetDao.addBudgetCategory(budgetCategory)
            }
            for (account in getSelectedAccounts()) {
                val budgetAccount =
                    BudgetAccount(id = Uuid.new(), accountId = account, budgetId = budget.id)
                database.budgetDao.addBudgetAccount(budgetAccount)
            }
            for (project in getSelectedProjects()) {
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
            for (receiver in getSelectedReceivers()) {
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
            val currentBudgetProjects = database.budgetDao.getProjects(budget.id)
            val currentHasNullProject = database.budgetDao.hasNullProject(budget.id)
            val selectedProjects = getSelectedProjects()
            for (project in currentBudgetProjects) {
                if (!selectedProjects.contains(project.id)) {
                    database.budgetDao.removeProject(budget.id, project.id)
                    needsUpdate = true
                }
            }
            if (currentHasNullProject && !getNullProject()) {
                database.budgetDao.removeEmptyProject(budget.id)
                needsUpdate = true
            }
            //Checking projects to add
            for (projectId in selectedProjects) {
                if (currentBudgetProjects.find { it.id == projectId } == null) {
                    val budgetProject =
                        BudgetProject(id = Uuid.new(), projectId = projectId, budgetId = budget.id)
                    database.budgetDao.addBudgetProject(budgetProject)
                    needsUpdate = true
                }
            }
            if (!currentHasNullProject && getNullProject()) {
                database.budgetDao.addBudgetProject(
                    BudgetProject(
                        id = Uuid.new(),
                        budgetId = budget.id,
                        projectId = null
                    )
                )
            }

            //Checking receivers to remove
            val currentBudgetReceivers = database.budgetDao.getReceivers(budget.id)
            val currentHasNullReceiver = database.budgetDao.hasNullReceiver(budget.id)
            val selectedReceivers = getSelectedReceivers()
            for (receiver in currentBudgetReceivers) {
                if (!selectedReceivers.contains(receiver.id)) {
                    database.budgetDao.removeReceiver(budget.id, receiver.id)
                    needsUpdate = true
                }
            }
            if (currentHasNullReceiver && !getNullReceiver()) {
                database.budgetDao.removeEmptyReceiver(budget.id)
                needsUpdate = true
            }
            //Checking receivers to add
            for (receiver in selectedReceivers) {
                if (currentBudgetReceivers.find { it.id == receiver } == null) {
                    val budgetReceiver =
                        BudgetReceiver(id = Uuid.new(), receiverId = receiver, budgetId = budget.id)
                    database.budgetDao.addBudgetReceiver(budgetReceiver)
                    needsUpdate = true
                }
            }
            if (!currentHasNullReceiver && getNullReceiver()) {
                database.budgetDao.addBudgetReceiver(
                    BudgetReceiver(
                        id = Uuid.new(),
                        budgetId = budget.id,
                        receiverId = null
                    )
                )
            }
        }

        needsUpdate = needsUpdate || processTags(budget.id)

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

        if (shouldCreateBudget)
            database.budgetDao.saveBudgetCreated(budget)
        else
            database.budgetDao.saveBudgetUpdated(budget)

        GlobalBus.post(DataChangeNotification("Budget", budget))

        onSave()
    }

    private suspend fun processTags(budgetId: Uuid): Boolean {
        val tagsToSave: Set<String> = HashSet(_tags.value.split(',').filter { it.isNotBlank() })
        val currentTags = database.budgetDao.getTags(budgetId)
        var tagsUpdated = false
        //Removing tags
        for (tag in currentTags) {
            if (!tagsToSave.contains(tag)) {
                database.budgetDao.removeTag(budgetId, tag)
                tagsUpdated = true
            }
        }
        //Adding new tags
        val allTags = database.tagDao.allTagsFlow.first()
        for (tag in tagsToSave) {
            if (!currentTags.contains(tag)) {
                if (!allTags.contains(tag)) database.tagDao.addTag(Tag(id = Uuid.new(), name = tag))
                database.budgetDao.addTag(Uuid.new(), budgetId, tag)
                tagsUpdated = true
            }
        }
        return tagsUpdated

    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _budgetIdFlow.map { it.toUUID() }
                .filter { it.isNotEmpty() }
                .collect {
                    database.budgetDao.getLive(it).firstOrNull()?.let { budget ->
                        setName(budget.name)
                        setType(budget.type)
                        if (budget.startDate != null && budget.endDate != null)
                            setDateRange(
                                budget.type.coerceDate(budget.startDate!!),
                                budget.type.coerceDate(budget.endDate!!)
                            )
                        budget.periodStart?.let { setPeriodStart(it.date) }
                        budget.periodEnd?.let { setPeriodEnd(it.date.minus(1, DateTimeUnit.DAY)) }
                        setLimit(budget.limit)

                        setSelectedCategories(
                            database.budgetDao.getCategories(budget.id).map { i -> i.id })
                        val projectIds = database.budgetDao.getProjects(budget.id).map { i -> i.id }
                        setSelectedProjects(
                            database.budgetDao.hasNullProject(budget.id),
                            projectIds
                        )
                        val accountIds = database.budgetDao.getAccounts(budget.id).map { i -> i.id }
                        setSelectedAccounts(accountIds)
                        val receiverIds =
                            database.budgetDao.getReceivers(budget.id).map { i -> i.id }
                        setSelectedReceivers(
                            database.budgetDao.hasNullReceiver(budget.id),
                            receiverIds
                        )
                        savedStateHandle["tags"] =
                            database.budgetDao.getTags(budget.id).joinToString(",")
                    }
                }
        }
    }
}
