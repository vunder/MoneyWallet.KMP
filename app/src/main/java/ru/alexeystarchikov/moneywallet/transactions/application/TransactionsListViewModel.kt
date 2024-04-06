package ru.alexeystarchikov.moneywallet.transactions.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import androidx.paging.map
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.getDateYear
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionsListViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle,
    private val applicationPrefsAccessor: ApplicationPreferenceAccessor,
    private val transactionPrefsAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor
) : ViewModel() {
    private val _reviewTypeFlow = MutableSharedFlow<ReviewType>(1)
    private val _searchPattern = savedStateHandle.getStateFlow("search", "")
    private val _selectedIds = savedStateHandle.getStateFlow("selected_ids", emptyList<String>())
    private val _forceUpdate = MutableStateFlow(0)

    val reviewType = _reviewTypeFlow.asSharedFlow()
    val searchText = _searchPattern
    val filter = savedStateHandle.getStateFlow("filter", TransactionFilterModeEnum.None)

    private val commonParameters = combine(
        _reviewTypeFlow,
        _searchPattern,
        filter
    ) { reviewType, pattern, filter -> Triple(reviewType, pattern, filter) }

    val transactions = commonParameters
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
        .map { list ->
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
            val currentYear = DateTimeHelper.year
            val yearProvider: ((Date) -> Int?) = {
                val yearValue = it.getDateYear()
                if (yearValue != currentYear)
                    yearValue
                else
                    null
            }

            val fields = transactionPrefsAccessor.transactionTemplateFields
            val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
            val hasProjectField = fields.contains(TransactionTemplateFields.Project)
            val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
            val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

            list.map {
                TransactionUiModel.from(
                    it,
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

    val hasFilter = filter.map { it.isNotNone }

    fun maskSelectedAsConfirmed() {
        val transactionDao = database.transactionDao
        for (transactionId in selectedIds.value) {
            val transaction = transactionDao[transactionId]
            transaction?.let { confirmTransaction(it) }
        }
        clearSelectedIds()
    }

    private fun confirmTransaction(transaction: Transaction) {
        val transactionDao = database.transactionDao
        val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
        transaction.isConfirmed = true
        transactionDao.update(transaction)
        if (transaction.otherTransactionId != null) {
            val otherTransaction = transactionDao[transaction.otherTransactionId!!]
            if (otherTransaction != null) {
                otherTransaction.isConfirmed = true
                transactionDao.update(otherTransaction)
            }
        }
        val newTransactionNotification = ModelFactory.toNotification(database, transaction)
        GlobalBus.post(
            TransactionNotificationPair(
                oldTransactionNotification,
                newTransactionNotification
            )
        )
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
    }

    fun deleteSelected() {
        for (transactionId in selectedIds.value) {
            val transaction = database.transactionDao[transactionId]
            transaction?.let { deleteTransaction(it) }
        }
        clearSelectedIds()
    }

    private fun deleteTransaction(transaction: Transaction) {
        val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
        GlobalBus.post(TransactionNotificationPair(oldTransactionNotification, null))
        var account = database.accountDao[transaction.accountId]
        if (account!!.balance == null) {
            account.balance = database.accountDao.getBalance(account.id)
        }
        account.balance = account.balance!!.subtract(transaction.amount)
        database.accountDao.update(account)
        if (transaction.otherTransactionId != null) {
            val otherTransaction = database.transactionDao[transaction.otherTransactionId!!]
            if (otherTransaction != null) {
                account = database.accountDao[otherTransaction.accountId]
                if (account!!.balance == null) account.balance =
                    database.accountDao.getBalance(account.id)
                account.balance = account.balance!!.subtract(otherTransaction.amount)
                database.accountDao.update(account)
            }
        }
        database.transactionDao.removeTransaction(transaction)
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
    }

    fun clearReceiverForSelected() {
        for (transactionId in selectedIds.value) {
            database.transactionDao[transactionId]?.let { transaction ->
                changeReceiverTransaction(transaction, null)
                transaction.otherTransactionId?.let {
                    database.transactionDao[it]?.let { otherTransaction ->
                        changeReceiverTransaction(otherTransaction, null)
                    }
                }
            }
        }
        clearSelectedIds()
    }

    fun changeReceiverForSelected(receiverId: UUID) {
        for (transactionId in selectedIds.value) {
            database.transactionDao[transactionId]?.let { transaction ->
                changeReceiverTransaction(transaction, receiverId)
                transaction.otherTransactionId?.let {
                    database.transactionDao[it]?.let { otherTransaction ->
                        changeReceiverTransaction(otherTransaction, receiverId)
                    }
                }
            }
        }
        clearSelectedIds()
    }

    private fun changeReceiverTransaction(transaction: Transaction, receiverId: UUID?) {
        val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
        transaction.receiverId = receiverId
        database.transactionDao.update(transaction)
        val newTransactionNotification = ModelFactory.toNotification(database, transaction)
        GlobalBus.post(
            TransactionNotificationPair(
                oldTransactionNotification,
                newTransactionNotification
            )
        )
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
    }

    fun changeCategoryForSelected(categoryId: UUID) {
        for (transactionId in selectedIds.value) {
            database.transactionDao[transactionId]?.let { transaction ->
                changeCategoryTransaction(transaction, categoryId)
                transaction.otherTransactionId?.let {
                    database.transactionDao[it]?.let { otherTransaction ->
                        changeCategoryTransaction(otherTransaction, categoryId)
                    }
                }
            }
        }
        clearSelectedIds()
    }

    private fun changeCategoryTransaction(transaction: Transaction, categoryId: UUID) {
        if (transaction.otherTransactionId == null) {
            val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
            if (database.transactionDao.hasSplits(transaction.id)) {
                //Updating split's project
                for (split in database.transactionDao.getSplits(transaction.id)) {
                    split.categoryId = categoryId
                    database.transactionDao.update(split)
                }
            } else {
                transaction.categoryId = categoryId
                database.transactionDao.update(transaction)
            }
            val newTransactionNotification = ModelFactory.toNotification(database, transaction)
            GlobalBus.post(
                TransactionNotificationPair(
                    oldTransactionNotification,
                    newTransactionNotification
                )
            )
            GlobalBus.post(DataChangeNotification("Transaction", transaction))
        }
    }

    fun clearProjectForSelected() {
        for (transactionId in selectedIds.value) {
            database.transactionDao[transactionId]?.let { transaction ->
                changeProjectTransaction(transaction, null)
                transaction.otherTransactionId?.let {
                    database.transactionDao[it]?.let { otherTransaction ->
                        changeProjectTransaction(otherTransaction, null)
                    }
                }
            }
        }
        clearSelectedIds()
    }

    fun changeProjectForSelected(projectId: UUID) {
        for (transactionId in selectedIds.value) {
            database.transactionDao[transactionId]?.let { transaction ->
                changeProjectTransaction(transaction, projectId)
                transaction.otherTransactionId?.let {
                    database.transactionDao[it]?.let { otherTransaction ->
                        changeProjectTransaction(otherTransaction, projectId)
                    }
                }
            }
        }
        clearSelectedIds()
    }

    private fun changeProjectTransaction(transaction: Transaction, projectId: UUID?) {
        val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
        val dao = database.transactionDao
        if (dao.hasSplits(transaction.id)) {
            //Updating split's project
            for (split in dao.getSplits(transaction.id)) {
                split.projectId = projectId
                dao.update(split)
            }
        } else {
            transaction.projectId = projectId
            dao.update(transaction)
        }
        val newTransactionNotification = ModelFactory.toNotification(database, transaction)
        GlobalBus.post(
            TransactionNotificationPair(
                oldTransactionNotification,
                newTransactionNotification
            )
        )
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
    }

    fun clearTagsForSelected() {
        for (transactionId in selectedIds.value) {
            database.transactionDao[transactionId]?.let { transaction ->
                changeTagsTransaction(transaction, emptyList())
                transaction.otherTransactionId?.let {
                    database.transactionDao[it]?.let { otherTransaction ->
                        changeTagsTransaction(otherTransaction, emptyList())
                    }
                }
            }
        }
        clearSelectedIds()
    }

    fun changeTagsForSelected(tags: List<String>) {
        for (transactionId in selectedIds.value) {
            database.transactionDao[transactionId]?.let { transaction ->
                changeTagsTransaction(transaction, tags)
                transaction.otherTransactionId?.let {
                    database.transactionDao[it]?.let { otherTransaction ->
                        changeTagsTransaction(otherTransaction, tags)
                    }
                }
            }
        }
        clearSelectedIds()
    }

    private fun changeTagsTransaction(transaction: Transaction, tags: List<String>) {
        val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
        database.tagDao.clear(transaction.id)
        tags.forEach { database.tagDao.addTag(transaction.id, it) }
        val newTransactionNotification = ModelFactory.toNotification(database, transaction)
        GlobalBus.post(
            TransactionNotificationPair(
                oldTransactionNotification,
                newTransactionNotification
            )
        )
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
    }

    fun removeLocationForSelected() {
        var hasChanged = false
        for (transactionId in selectedIds.value) {
            if (database.transactionDao.hasLocation(transactionId)) {
                val transaction = database.transactionDao[transactionId]
                val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
                database.transactionDao.removeLocation(transactionId)
                val newTransactionNotification = ModelFactory.toNotification(database, transaction)
                GlobalBus.post(
                    TransactionNotificationPair(
                        oldTransactionNotification,
                        newTransactionNotification
                    )
                )
                GlobalBus.post(DataChangeNotification("TransactionLocation", null))
                hasChanged = true
            }
        }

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
