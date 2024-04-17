package ru.alexeystarchikov.moneywallet.transactions.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.preferences.transactions.domain.TransactionsUseCasesFactory
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class TransactionsListViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle,
    private val applicationPrefsAccessor: ApplicationPreferenceAccessor,
    private val transactionPrefsAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor,
    private val useCasesFactory: TransactionsUseCasesFactory
) : ViewModel() {
    private val _reviewTypeFlow = MutableSharedFlow<ReviewType>(1)
    private val _searchPattern = savedStateHandle.getStateFlow("search", "")
    private val _interpolatedSearchPattern = _searchPattern.debounce(400).distinctUntilChanged()
    private val _selectedIds = savedStateHandle.getStateFlow("selected_ids", emptyList<String>())
    private val _forceUpdate = MutableStateFlow(0)

    val reviewType = _reviewTypeFlow.asSharedFlow()
    val searchText = _searchPattern
    val hasSearchText get() = _searchPattern.value.isNotEmpty()
    val searchModeFlow = _interpolatedSearchPattern.map { it.isNotEmpty() }
    val filter = savedStateHandle.getStateFlow("filter", TransactionFilterModeEnum.None)

    private val commonParameters = combine(
        _reviewTypeFlow,
        _interpolatedSearchPattern,
        filter
    ) { reviewType, pattern, filter -> Triple(reviewType, pattern, filter) }

    val transactions: Flow<PagingData<TransactionUiModel>> = commonParameters
        .combine(_forceUpdate) { source, _ -> source }
        .flatMapLatest {
            val factory = database.transactionDao.getReviewTransactions(
                it.first,
                it.second,
                it.third,
                applicationPrefsAccessor.yearlyDashboardValuesMonth
            )
            val config = PagingConfig(
                enablePlaceholders = true,
                pageSize = 100
//                prefetchDistance = 50,
//                pageSize = 25,
//                initialLoadSize = 50,
//                maxSize = 200 // Must be at least pageSize + 2*prefetchDist
            )
            Pager(config, pagingSourceFactory = factory.asPagingSourceFactory()).flow
        }
        .map { pagingData ->
            val dateFormat = SimpleDateFormat(
                transactionPrefsAccessor.dateFormat,
                Locale.getDefault()
            )
            val timeFormat = SimpleDateFormat(
                transactionPrefsAccessor.timeFormat,
                Locale.getDefault()
            )
            val dateProvider: ((Date) -> String) = { dateFormat.format(it) }
            val timeProvider: ((Date) -> String) =
                if (transactionPrefsAccessor.showTime) { date ->
                    timeFormat.format(date)
                } else { _ -> "" }
            val currentYear = YearMonth.now().year
            val yearProvider: ((LocalDate) -> Int?) = {
                val yearValue = it.year
                if (yearValue != currentYear)
                    yearValue
                else
                    null
            }
            val dayMonthProvider: ((Date) -> LocalDate) = {
                val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                    time = it
                }

                LocalDate.of(
                    calendar[Calendar.YEAR],
                    calendar[Calendar.MONTH] + 1,
                    calendar[Calendar.DAY_OF_MONTH]
                )
            }

            val fields = transactionPrefsAccessor.transactionTemplateFields
            val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
            val hasProjectField = fields.contains(TransactionTemplateFields.Project)
            val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
            val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

            return@map if (transactionPrefsAccessor.groupTransactions)
                pagingData.map {
                    it.currency.setPreserveDecimals(transactionPrefsAccessor.preserveDecimals)
                    TransactionUiModel.DataUiModel.from(
                        it,
                        dayMonthProvider,
                        yearProvider,
                        dateProvider,
                        timeProvider,
                        memoProcessor,
                        hasReceiver = hasReceiverField,
                        hasProject = hasProjectField,
                        hasMemo = hasMemoField,
                        hasTags = hasTagsField
                    )
                }
                    .insertSeparators { before: TransactionUiModel.DataUiModel?, after: TransactionUiModel.DataUiModel? ->
                        if (after != null && before?.date?.dayMonth != after.date.dayMonth)
                            TransactionUiModel.SeparatorUiModel(after.date.dayMonth.toString())
                        else
                            null
                    }
            else
                pagingData.map {
                    TransactionUiModel.DataUiModel.from(
                        it,
                        dayMonthProvider,
                        yearProvider,
                        dateProvider,
                        timeProvider,
                        memoProcessor,
                        hasReceiver = hasReceiverField,
                        hasProject = hasProjectField,
                        hasMemo = hasMemoField,
                        hasTags = hasTagsField
                    ) as TransactionUiModel
                }

        }
        .cachedIn(viewModelScope)

    val selectedAmountText = combine(
        database.currencyRepo.mainCurrency,
        _selectedIds
    ) { currency, ids ->
        val amount = database.transactionDao.sumTransactions(ids.map { it.toUUID() })
        currency.amountToText(amount)
    }

    val filterPanelText = commonParameters
        .flatMapLatest {
            if (it.second.isBlank() && it.third.isNone)
                flowOf("" to 0)
            else
                combine(
                    database.currencyRepo.mainCurrency,
                    database.transactionDao.getReviewSum(
                        it.first,
                        it.second,
                        it.third,
                        applicationPrefsAccessor.yearlyDashboardValuesMonth
                    ),
                    database.transactionDao.getReviewCount(
                        it.first,
                        it.second,
                        it.third,
                        applicationPrefsAccessor.yearlyDashboardValuesMonth
                    )
                ) { currency, amount, count ->
                    currency.amountToText(amount) to count
                }
        }

    fun setReviewType(value: ReviewType) = viewModelScope.launch {
        _reviewTypeFlow.emit(value)
        savedStateHandle["review"] = value
    }

    fun setSearchPattern(value: String) {
        savedStateHandle["search"] = value
    }

    fun setFilter(value: TransactionFilterModeEnum) {
        savedStateHandle["filter"] = value
    }

    fun clearFilter() {
        setFilter(TransactionFilterModeEnum.None)
    }

    fun clearSelectedIds() {
        savedStateHandle["selected_ids"] = emptyList<String>()
    }

    val selectionMode = _selectedIds.map { it.isNotEmpty() }
    val selectedIds = _selectedIds
        .map { it.map { i -> i.toUUID() } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun triggerSelected(id: UUID) {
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
        get() = filter.value.isNotNone
    val hasFilterFlow = filter.map { it.isNotNone }

    fun maskSelectedAsConfirmed() {
        useCasesFactory.getConfirmTransactionsUseCase()(selectedIds.value)
        clearSelectedIds()
    }

    fun deleteSelected() {
        useCasesFactory.getDeleteTransactionsUseCase()(selectedIds.value)
        clearSelectedIds()
    }

    fun clearReceiverForSelected() {
        useCasesFactory.getChangeReceiverUseCase()(null, selectedIds.value)
        clearSelectedIds()
    }

    fun changeReceiverForSelected(receiverId: UUID) {
        useCasesFactory.getChangeReceiverUseCase()(receiverId, selectedIds.value)
        clearSelectedIds()
    }

    fun changeCategoryForSelected(categoryId: UUID) {
        useCasesFactory.getChangeCategoryUseCase()(categoryId, selectedIds.value)
        clearSelectedIds()
    }

    fun clearProjectForSelected() {
        useCasesFactory.getChangeProjectUseCase()(null, selectedIds.value)
        clearSelectedIds()
    }

    fun changeProjectForSelected(projectId: UUID) {
        useCasesFactory.getChangeProjectUseCase()(projectId, selectedIds.value)
        clearSelectedIds()
    }

    fun clearTagsForSelected() {
        useCasesFactory.getChangeTagsUseCase()(emptyList(), selectedIds.value)
        clearSelectedIds()
    }

    fun changeTagsForSelected(tags: List<String>) {
        useCasesFactory.getChangeTagsUseCase()(tags, selectedIds.value)
        clearSelectedIds()
    }

    fun removeLocationForSelected() {
        val hasChanged = useCasesFactory.getRemoveLocationUseCase()(selectedIds.value)
        clearSelectedIds()
        if (hasChanged)
            _forceUpdate.update { it + 1 }
    }

    val transactionOperations
        get() = applicationPrefsAccessor.transactionOperationsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                applicationPrefsAccessor.transactionOperations
            )
}
