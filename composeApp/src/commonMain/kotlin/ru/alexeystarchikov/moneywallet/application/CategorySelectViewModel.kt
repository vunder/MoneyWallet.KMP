package ru.alexeystarchikov.moneywallet.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@OptIn(FlowPreview::class)
class CategorySelectViewModel(
    private val database: IMoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
) : ViewModel() {
    private val _filterFlow = MutableStateFlow("")
    private val filter = _filterFlow.debounce(300).distinctUntilChanged()

    val topFrequentCategories = filter
        .map {
            if (it.isEmpty()) {
                val threeMonthAgoDate = currentLocalDateTime().let { now ->
                    now.date.minus(90, DateTimeUnit.DAY).atTime(now.time)
                }
                database.categoryDao.getTopFrequentCategories(threeMonthAgoDate, 5)
            } else {
                emptyList()
            }
        }
        .map { list ->
            list.map {
                if (it.isIncome)
                    CategoryUiModel.IncomeCategoryUiModel(
                        it.id,
                        it.name,
                        it.name,
                        it.fullName ?: ""
                    )
                else
                    CategoryUiModel.ExpenseCategoryUiModel(
                        it.id,
                        it.name,
                        it.name,
                        it.fullName ?: ""
                    )
            }.toImmutableList()
        }

    val categories = combine(database.categoryDao.getStructured(), filter) { categories, filter ->
        filterCategories(categories, filter)
    }
        .map { list ->
            list.map {
                val name = CharArray(it.level * 5) { ' ' }.concatToString() + it.name
                if (it.isIncome)
                    CategoryUiModel.IncomeCategoryUiModel(
                        it.id,
                        name,
                        it.name,
                        it.fullName ?: ""
                    )
                else
                    CategoryUiModel.ExpenseCategoryUiModel(
                        it.id,
                        name,
                        it.name,
                        it.fullName ?: ""
                    )
            }.toImmutableList()
        }

    fun setFilter(value: String) = _filterFlow.update { value }

    fun setLastUsedCategoryId(value: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setLastUsedCategoryId(value)
    }

    val lastUsedCategoryId = preferenceAccessor.lastUsedCategoryIdFlow.distinctUntilChanged()
        .onEach { Log.d("", "lastUsedCategoryIdFlow=$it") }
    val lastUsedTransferAccountId =
        preferenceAccessor.lastUsedTransferAccountIdFlow.distinctUntilChanged()
            .onEach { Log.d("", "lastUsedTransferAccountIdFlow=$it") }

    fun setLastUsedTransferAccountId(value: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setLastUsedTransferAccountId(value)
    }

    private fun filterCategories(
        categories: List<CategoryWithLevel>,
        query: String
    ): List<CategoryWithLevel> {
        if (query.isBlank())
            return categories

        val directMatches = categories.filter { it.name.contains(query, true) }
        val result = mutableListOf<CategoryWithLevel>()
        for (match in directMatches) {
            result.add(match)
            var parentId = match.parentId
            while (parentId != null) {
                val p = categories.find { it.id == parentId }
                p?.let { result.add(it) }
                parentId = p?.parentId
            }
        }
        return result.distinctBy { it.id }.sortedBy { "${if (it.isIncome) 0 else 1}${it.fullName}" }
    }

    val activateCategorySearch = transactionPreferenceAccessor.activateCategorySearchFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun add(
        name: String,
        description: String,
        income: Boolean,
        parent: CategoryUiModel?,
        onSave: (Category) -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        val category = Category(
            id = Uuid.new(),
            name = name,
            description = description.ifBlank { null },
            isIncome = income,
            fullName = if (parent != null) "${parent.fullName}:$name" else name,
            parentId = parent?.id
        )
        database.categoryDao.add(category)
        GlobalBus.post(DataChangeNotification("Category", category))
        withContext(Dispatchers.Main) {
            onSave(category)
        }
    }
}
