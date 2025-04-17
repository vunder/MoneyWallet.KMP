package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModel(
    private val database: IMoneyWalletDatabase,
    private val modelFactory: CategoryUiModelFactory
) : ViewModel() {
    private val query = MutableStateFlow("")

    val categories = query.map { it.trim() }
        .flatMapLatest { query ->
            database.categoryDao.getStructured().map { filterCategories(it, query) }
        }
        .map { list ->
            list.map {
                modelFactory.from(
                    entity = Category(
                        id = it.id,
                        name = CharArray(5 * it.level) { ' ' }.concatToString() + it.name,
                        isIncome = it.isIncome,
                        parentId = it.parentId,
                        fullName = it.fullName
                    ),
                    sourceName = it.name
                )
            }.toImmutableList()
        }

    fun setQuery(text: String) =
        query.update { text }

    fun add(
        name: String,
        description: String,
        income: Boolean,
        parent: CategoryUiModel?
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
    }

    suspend fun getCategory(id: Uuid) = database.categoryDao.getFlow(id).first()

    fun update(category: Category) = viewModelScope.launch(Dispatchers.IO) {
        database.runInTransaction {
            val sourceCategory = database.categoryDao.getFlow(category.id).first()
            database.categoryDao.update(category)
            if (sourceCategory?.fullName != category.fullName) {
                updateFullNameOnDelete(category, category)
            }
            GlobalBus.post(DataChangeNotification("Category", category))
        }
    }

    fun delete(id: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        val dbCategory = database.categoryDao.getFlow(id).first() ?: return@launch
        val parent = if (dbCategory.parentId != null)
            database.categoryDao.getFlow(dbCategory.parentId).first()
        else
            null
        updateFullNameOnDelete(dbCategory, parent)
        // Удаляем категорию из базы
        database.categoryDao.delete(dbCategory)
        GlobalBus.post(DataChangeNotification("Category", dbCategory))
    }

    private suspend fun updateFullNameOnDelete(category: Category?, parentCategory: Category?) {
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
