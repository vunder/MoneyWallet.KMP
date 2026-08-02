package ru.alexeystarchikov.moneywallet.transactions.application

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionFilter
import ru.alexeystarchikov.moneywallet.dao.getReviewCount
import ru.alexeystarchikov.moneywallet.dao.getReviewSum
import ru.alexeystarchikov.moneywallet.dao.getReviewTransactions
import ru.alexeystarchikov.moneywallet.dao.sumTransactions
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.DashboardHelper
import ru.alexeystarchikov.moneywallet.helpers.SearchErrorHandler
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.buildFtsQuery
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.services.notifications.models.SqlTableNotification
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsUseCasesFactory
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

@Immutable
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class, FormatStringsInDatetimeFormats::class)
class TransactionsListViewModel(
    private val database: IMoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle,
    applicationPrefsAccessor: ApplicationPreferenceAccessor,
    private val transactionPrefsAccessor: TransactionPreferenceAccessor,
    private val useCasesFactory: TransactionsUseCasesFactory,
    private val widgetHelper: WidgetHelper,
    private val platform: Platform,
    crashLogger: CrashLogger
) : ViewModel() {
    private val reviewSumErrorHandler =
        SearchErrorHandler(crashLogger, "TransactionsListViewModel.getReviewSum")
    private val reviewCountErrorHandler =
        SearchErrorHandler(crashLogger, "TransactionsListViewModel.getReviewCount")
    data class Params(
        val reviewType: ReviewType,
        val searchPattern: String,
        val filterMode: TransactionFilterModeEnum,
        val yearlyMonth: Int
    )

    private val _reviewTypeFlow = savedStateHandle.getStateFlow<String?>("review", null)
    private val _searchPattern = savedStateHandle.getStateFlow("search", "")
    private val _interpolatedSearchPattern = _searchPattern
        .debounce(400.milliseconds)
        .distinctUntilChanged()
        .map { it.trim() }
    private val _selectedIds = savedStateHandle.getStateFlow("selected_ids", emptyList<String>())
    private val _forceTransactionsUpdate = MutableStateFlow(0)

    val reviewType = _reviewTypeFlow.filterNotNull().map { ReviewType.valueOf(it) }
    val searchText = _searchPattern
    val hasSearchText get() = _searchPattern.value.isNotEmpty()
    val searchModeFlow = _interpolatedSearchPattern.map { it.isNotEmpty() }
    private val _filter =
        savedStateHandle.getStateFlow("filter", TransactionFilterModeEnum.None.name)
    val filter = _filter
        .map { TransactionFilterModeEnum.valueOf(it) }

    private val commonParameters = combine(
        reviewType.distinctUntilChanged(),
        _interpolatedSearchPattern,
        filter,
        applicationPrefsAccessor.yearlyDashboardValuesMonthFlow
    ) { reviewType, pattern, filter, yearlyMonth ->
        Params(reviewType, pattern, filter, yearlyMonth)
    }

    private fun paramsToFilters(params: Params): List<TransactionFilter> {
        val filters = ArrayList<TransactionFilter>()
        if (params.reviewType != ReviewType.Total) {
            val reviewHelper = DashboardHelper(params.yearlyMonth)
            val dateStart: LocalDateTime
            val dateEnd: LocalDateTime
            when {
                params.reviewType.isDay -> {
                    dateStart = reviewHelper.dayStart
                    dateEnd = reviewHelper.dayEnd
                }

                params.reviewType.isWeek -> {
                    dateStart = reviewHelper.weekStart
                    dateEnd = reviewHelper.weekEnd
                }

                params.reviewType.isYear -> {
                    dateStart = reviewHelper.yearStart
                    dateEnd = reviewHelper.yearEnd
                }

                else -> { //if (reviewType.isMonth()) {
                    dateStart = reviewHelper.monthStart
                    dateEnd = reviewHelper.monthEnd
                }
            }
            filters.add(TransactionFilter.DateRangeFilter(dateStart, dateEnd))
            if (params.reviewType.isExpense)
                filters.add(TransactionFilter.ExpensesFilter)
            else if (params.reviewType.isIncome)
                filters.add(TransactionFilter.IncomesFilter)
        }

        if (params.filterMode != TransactionFilterModeEnum.None)
            filters.add(TransactionFilter.TransactionTypeFilter(params.filterMode))

        if (params.searchPattern.isNotBlank()) {
            val ftsQuery = buildFtsQuery(params.searchPattern)
            if (ftsQuery != null) filters.add(TransactionFilter.TextFilter(ftsQuery))

            val dateFormat = LocalDate.Format { byUnicodePattern(platform.shortDateFormat) }
            dateFormat.parseOrNull(params.searchPattern)?.let { date ->
                filters.add(TransactionFilter.DateFilter(date.atTime(0, 0)))
            }

            params.searchPattern.toDoubleOrNull()?.let { doubleValue ->
                val amount = BigDecimal.fromDouble(doubleValue).abs()
                filters.add(
                    TransactionFilter.AmountFilter(
                        amount * BigDecimal.fromDouble(0.95),
                        amount * BigDecimal.fromDouble(1.05)
                    )
                )
            }
        }

        return filters
    }

    val transactions: Flow<PagingData<TransactionUiModel>> = commonParameters
        .combine(_forceTransactionsUpdate) { source, _ -> paramsToFilters(source) }
        .flatMapLatest {
            val preserveDecimals = transactionPrefsAccessor.preserveDecimalsFlow.first()
            val dateFormat = transactionPrefsAccessor.dateFormatFlow.first().let { fmt ->
                LocalDateTime.Format { byUnicodePattern(fmt) }
            }
            val timeFormat =
                LocalDateTime.Format { byUnicodePattern(transactionPrefsAccessor.timeFormat) }
            val dateProvider: ((LocalDateTime) -> String) = { dt -> dt.format(dateFormat) }
            val timeProvider: ((LocalDateTime) -> String) =
                if (transactionPrefsAccessor.showTimeFlow.first()) { date ->
                    timeFormat.format(date)
                } else { _ -> "" }

            val currentYear = currentLocalDateTime().year
            val yearProvider: ((LocalDateTime) -> Int?) = { dt ->
                val yearValue = dt.year
                if (yearValue != currentYear)
                    yearValue
                else
                    null
            }

            val fields = transactionPrefsAccessor.transactionTemplateFieldsFlow.first()
            val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
            val hasProjectField = fields.contains(TransactionTemplateFields.Project)
            val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
            val hasTagsField = fields.contains(TransactionTemplateFields.Tags)
            val groupTransactions = transactionPrefsAccessor.groupTransactionsFlow.first()

            val config = PagingConfig(
                enablePlaceholders = true,
                pageSize = 100
            )
            Pager(
                config = config,
                pagingSourceFactory = { database.transactionDao.getReviewTransactions(it) }
            ).flow
                .map { pagingData ->
                    return@map if (groupTransactions)
                        pagingData.map { x ->
                            TransactionUiModel.DataUiModel.from(
                                x,
                                x.transaction.amount.formatWith(
                                    platform,
                                    x.currency,
                                    preserveDecimals
                                ),
                                yearProvider,
                                dateProvider,
                                timeProvider,
                                hasReceiver = hasReceiverField,
                                hasProject = hasProjectField,
                                hasMemo = hasMemoField,
                                hasTags = hasTagsField
                            )
                        }
                            .insertSeparators { before: TransactionUiModel.DataUiModel?, after: TransactionUiModel.DataUiModel? ->
                                if (after != null && before?.date?.value?.date != after.date.value.date)
                                    TransactionUiModel.SeparatorUiModel(after.date.value.date.toString())
                                else
                                    null
                            }
                    else
                        pagingData.map { x ->
                            TransactionUiModel.DataUiModel.from(
                                x,
                                x.transaction.amount.formatWith(
                                    platform,
                                    x.currency,
                                    preserveDecimals
                                ),
                                yearProvider,
                                dateProvider,
                                timeProvider,
                                hasReceiver = hasReceiverField,
                                hasProject = hasProjectField,
                                hasMemo = hasMemoField,
                                hasTags = hasTagsField
                            ) as TransactionUiModel
                        }
                }
        }
        .cachedIn(viewModelScope)

    val selectedAmountText = combine(
        database.currencyRepo.mainCurrency,
        _selectedIds,
        transactionPrefsAccessor.preserveDecimalsFlow
    ) { currency, ids, preserveDecimals ->
        val amount = database.transactionDao.sumTransactions(ids.map { it.toUUID() })
        amount.formatWith(platform, currency, preserveDecimals)
    }

    val filterPanelText = commonParameters
        .combine(_forceTransactionsUpdate) { source, _ -> source }
        .flatMapLatest {
            if (it.searchPattern.isBlank() && it.filterMode.isNone)
                flowOf("" to 0)
            else {
                val filters = paramsToFilters(it)
                combine(
                    database.currencyRepo.mainCurrency,
                    transactionPrefsAccessor.preserveDecimalsFlow,
                    with(reviewSumErrorHandler) {
                        database.transactionDao.getReviewSum(filters).catchSearchErrors(BigDecimal.zero())
                    },
                    with(reviewCountErrorHandler) {
                        database.transactionDao.getReviewCount(filters).catchSearchErrors(0)
                    }
                ) { currency, preserveDecimals, amount, count ->
                    amount.formatWith(platform, currency, preserveDecimals) to count
                }
            }
        }

    fun setReviewType(value: ReviewType) {
        savedStateHandle["review"] = value.name
    }

    fun setSearchPattern(value: String) {
        savedStateHandle["search"] = value
    }

    fun setFilter(value: TransactionFilterModeEnum) {
        savedStateHandle["filter"] = value.name
    }

    fun clearFilter() {
        setFilter(TransactionFilterModeEnum.None)
    }

    fun clearSelectedIds() {
        savedStateHandle["selected_ids"] = emptyList<String>()
    }

    val selectionMode = _selectedIds.map { it.isNotEmpty() }
    val selectedIds = _selectedIds
        .map { getSelectedIds(it) }

    fun triggerSelected(id: Uuid) {
        savedStateHandle.get<List<String>>("selected_ids")?.let { list ->
            val set = list.toMutableSet()
            val key = id.asString()
            val updated = if (set.contains(key))
                set.remove(key)
            else
                set.add(key)
            if (updated)
                savedStateHandle["selected_ids"] = set.toList()
        }
    }

    val hasFilter
        get() = TransactionFilterModeEnum.valueOf(_filter.value).isNotNone
    val hasFilterFlow = filter.map { it.isNotNone }

    fun maskSelectedAsConfirmed() = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getConfirmTransactionsUseCase()(getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    private fun getSelectedIds(value: List<String>) = value.map { it.toUUID() }

    fun deleteSelected() = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getDeleteTransactionsUseCase()(getSelectedIds(_selectedIds.value))
        widgetHelper.updateAllWidgets()
        clearSelectedIds()
    }

    fun clearReceiverForSelected() = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeReceiverUseCase()(null, getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun changeReceiverForSelected(receiverId: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeReceiverUseCase()(receiverId, getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun changeCategoryForSelected(categoryId: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeCategoryUseCase()(categoryId, getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun clearProjectForSelected() = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeProjectUseCase()(null, getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun changeProjectForSelected(projectId: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeProjectUseCase()(projectId, getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun clearTagsForSelected() = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeTagsUseCase()(emptyList(), getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun changeTagsForSelected(tags: List<String>) = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeTagsUseCase()(tags, getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun removeLocationForSelected() = viewModelScope.launch(Dispatchers.IO) {
        val hasChanged =
            useCasesFactory.getRemoveLocationUseCase()(getSelectedIds(_selectedIds.value))
        clearSelectedIds()
        if (hasChanged)
            _forceTransactionsUpdate.update { it + 1 }
    }

    val transactionOperations = applicationPrefsAccessor.transactionOperationsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, TransactionOperations.DefaultSet)

    init {
        viewModelScope.launch {
            EventsReceiver().subscribe<SqlTableNotification> {
                if (it.tableName == "Transaction") {
                    _forceTransactionsUpdate.update { x -> x + 1 }
                }
            }
        }
    }
}
