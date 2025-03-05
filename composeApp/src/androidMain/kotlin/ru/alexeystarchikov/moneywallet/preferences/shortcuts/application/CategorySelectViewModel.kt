package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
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
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(FlowPreview::class, ExperimentalUuidApi::class)
class CategorySelectViewModel(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
) : ViewModel() {
    private val _filterFlow = MutableStateFlow("")
    private val filter = _filterFlow.debounce(300).distinctUntilChanged()

    val topFrequentCategories = filter
        .map { if (it.isEmpty()) database.categoryDao.topFrequentCategories else emptyList() }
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
                val name = String.format(
                    "%s%s",
                    String(CharArray(it.level * 5)).replace('\u0000', ' '),
                    it.name
                )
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
//        preferenceAccessor.setLastUsedTransferAccountId(null)
        preferenceAccessor.setLastUsedCategoryId(value)
    }

    val lastUsedCategoryId = preferenceAccessor.lastUsedCategoryIdFlow.distinctUntilChanged()
        .onEach { Log.d("", "lastUsedCategoryIdFlow=$it") }
    val lastUsedTransferAccountId = preferenceAccessor.lastUsedTransferAccountIdFlow.distinctUntilChanged()
        .onEach { Log.d("", "lastUsedTransferAccountIdFlow=$it") }

    fun setLastUsedTransferAccountId(value: Uuid) = viewModelScope.launch(Dispatchers.IO) {
//        preferenceAccessor.setLastUsedCategoryId(null)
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

    val activateCategorySearchFlow = transactionPreferenceAccessor.activateCategorySearchFlow
        .distinctUntilChanged()
    val activateCategorySearch = transactionPreferenceAccessor.activateCategorySearchFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun add(
        name: String,
        description: String,
        income: Boolean,
        parent: CategoryUiModel?
    ): Category {
        val category = Category(
            name = name,
            description = description.ifBlank { null },
            isIncome = income,
            fullName = if (parent != null) "${parent.fullName}:$name" else name,
            parentId = parent?.id
        )
        database.categoryDao.add(category)
        GlobalBus.post(DataChangeNotification("Category", category))
        return category
    }
}
