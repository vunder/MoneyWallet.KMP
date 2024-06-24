package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val modelFactory: CategoryUiModelFactory
) : ViewModel() {
    private val query = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val categories = query.map { it.trim() }
        .flatMapLatest { query ->
            database.categoryDao.getStructured().map { filterCategories(it, query) }
        }
        .map { list ->
            list.map {
                modelFactory.from(
                    entity = Category(
                        id = it.id,
                        name = String(CharArray(5 * it.level).apply { fill(' ') }) + it.name,
                        isIncome = it.isIncome,
                        parentId = it.parentId,
                        fullName = it.fullName
                    ),
                    sourceName = it.name
                )
            }.toImmutableList()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())

    val categoriesTree: Flow<List<Category>>
        get() = query.map { it.trim() }
            .flatMapLatest { query ->
                database.categoryDao.getStructured()
                    .map { filterCategories(it, query) }
            }
            .map { list ->
                list.map {
                    Category(
                        id = it.id,
                        name = String(CharArray(5 * it.level).apply { fill(' ') }) + it.name,
                        isIncome = it.isIncome,
                        parentId = it.parentId,
                        fullName = it.fullName
                    )
                }
            }

    fun setQuery(text: String) =
        query.update { text }

    fun add(
        name: String,
        description: String,
        income: Boolean,
        parent: CategoryUiModel?
    ) {
        val category = Category(
            name = name,
            description = description.ifBlank { null },
            isIncome = income,
            fullName = if (parent != null) "${parent.fullName}:$name" else name,
            parentId = parent?.id
        )
        database.categoryDao.add(category)
        GlobalBus.post(DataChangeNotification("Category", category))
    }

    fun getCategory(id: UUID) = database.categoryDao[id]

    fun update(category: Category) {
        database.runInTransaction {
            val sourceCategory = database.categoryDao[category.id]
            database.categoryDao.update(category)
            if (sourceCategory?.fullName != category.fullName) {
                updateFullNameOnDelete(category, category)
            }
            GlobalBus.post(DataChangeNotification("Category", category))
        }
    }

    fun delete(id: UUID) {
        database.runInTransaction {
            val dbCategory = database.categoryDao[id] ?: return@runInTransaction
            val parent = if (dbCategory.parentId != null)
                database.categoryDao[dbCategory.parentId]
            else
                null
            updateFullNameOnDelete(dbCategory, parent)
            // Удаляем категорию из базы
            database.categoryDao.delete(dbCategory)
            GlobalBus.post(DataChangeNotification("Category", dbCategory))
        }
    }

    private fun updateFullNameOnDelete(category: Category?, parentCategory: Category?) {
        for (subCategory in database.categoryDao.getSubcategories(category!!.id)) {
            val prefix =
                if (parentCategory != null) parentCategory.fullName + ":" else ""
            subCategory.fullName = prefix + subCategory.name
            subCategory.parentId = parentCategory?.id
            database.categoryDao.update(subCategory)
            updateFullNameOnDelete(subCategory, subCategory)
        }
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
}
