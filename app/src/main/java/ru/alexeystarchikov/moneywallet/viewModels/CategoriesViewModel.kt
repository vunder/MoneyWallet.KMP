package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import javax.inject.Inject

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private val query = MutableStateFlow("")

    val categoriesTree: Flow<List<Category>>
        get() = query.map { it.trim() }
            .flatMapLatest { database.categoryDao.getStructured(it) }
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
}
