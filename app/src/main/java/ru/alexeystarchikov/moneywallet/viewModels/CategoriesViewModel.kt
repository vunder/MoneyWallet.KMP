package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private val query = MutableStateFlow("")

    val categoriesTree: Flow<List<Category>>
        get() = query.map { it.trim() }
            .flatMapLatest { query ->
                database.categoryDao.getStructured("")
                    .map { it.toMutableList().apply { filterCategories(this, query) } }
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

    fun update(category: Category) {
        database.runInTransaction {
            val sourceCategory = database.categoryDao[category.id]
            database.categoryDao.update(category)
            if (sourceCategory!!.fullName != category.fullName) {
                updateFullNameOnDelete(category, category)
            }
            GlobalBus.post(DataChangeNotification("Category", category))
        }
    }

    fun delete(category: Category) {
        database.runInTransaction {
            val dbCategory = database.categoryDao[category.id] ?: return@runInTransaction
            val parent =
                if (dbCategory.parentId != null) database.categoryDao[dbCategory.parentId] else null
            updateFullNameOnDelete(dbCategory, parent)
            //Удаляем категорию из базы
            database.categoryDao.delete(dbCategory)
            GlobalBus.post(DataChangeNotification("Category", category))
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

    private fun filterCategories(categories: MutableList<CategoryWithLevel>, query: String) {
        if (query.isBlank())
            return

        // Going from the bottom to the top because items will be sorted in a tree:
        // children will always follow right after the parent
        var i = categories.size
        var parentId: UUID? = null
        while (--i >= 0) {
            if (categories[i].name.contains(query, true)) {// Found matching item
                parentId = categories[i].parentId
                while (--i >= 0 && categories[i].level != 0) {// Going up until parent
                    if (categories[i].id == parentId) {
                        parentId = categories[i].parentId
                    } else {
                        categories.removeAt(i)
                    }
                }
            } else {
                categories.removeAt(i)
            }
        }
    }
}
