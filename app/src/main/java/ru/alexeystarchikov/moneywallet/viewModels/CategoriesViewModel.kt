package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase
) : ViewModel() {
    private val query = MutableStateFlow("")

    val categories: Flow<List<Category>>
        get() = query
            .flatMapLatest {
                if (it.isBlank())
                    mDatabase.categoryRepo.all
                else
                    mDatabase.categoryDao.getAllFlow(it)
            }

    val categoriesTree: Flow<List<Category>>
        get() = categories
            .map { it.toMutableList() }
            .map { list ->
                val categories: MutableList<Category> = ArrayList(list.size)
                var i = 0
                while (i < list.size) {
                    val category = list[i]
                    if (category.parentId == null) {
                        list.remove(category)
                        fillCategories(list, categories, category, 0)
                        i = 0
                    } else {
                        ++i
                    }
                }
                categories
            }

    suspend fun setQuery(text: String) {
        query.emit(text)
    }

    private fun fillCategories(
        source: MutableList<Category>,
        dest: MutableList<Category>,
        parent: Category,
        level: Int
    ) {
        val prefix = CharArray(5 * level)
        Arrays.fill(prefix, ' ')
        val newCategory = Category(String(prefix) + parent.name, parent.isIncome)
        newCategory.id = parent.id
        newCategory.parentId = parent.parentId
        newCategory.fullName = parent.fullName
        dest.add(newCategory)
        var i = 0
        while (i < source.size) {
            val category = source[i]
            if (category.parentId == parent.id) {
                source.remove(category)
                fillCategories(source, dest, category, level + 1)
            } else {
                ++i
            }
        }
    }

    fun update(category: Category) {
        mDatabase.runInTransaction {
            val sourceCategory = mDatabase.categoryDao[category.id]
            mDatabase.categoryDao.update(category)
            if (sourceCategory!!.fullName != category.fullName) {
                updateFullNameOnDelete(category, category)
            }
            GlobalBus.post(DataChangeNotification("Category", category))
        }
    }

    fun delete(category: Category) {
        mDatabase.runInTransaction {
            val dbCategory = mDatabase.categoryDao[category.id] ?: return@runInTransaction
            val parent =
                if (dbCategory.parentId != null) mDatabase.categoryDao[dbCategory.parentId] else null
            updateFullNameOnDelete(dbCategory, parent)
            //Удаляем категорию из базы
            mDatabase.categoryDao.delete(dbCategory)
            GlobalBus.post(DataChangeNotification("Category", category))
        }
    }

    private fun updateFullNameOnDelete(category: Category?, parentCategory: Category?) {
        for (subCategory in mDatabase.categoryDao.getSubcategories(category!!.id)) {
            val prefix =
                if (parentCategory != null) parentCategory.fullName + ":" else ""
            subCategory.fullName = prefix + subCategory.name
            subCategory.parentId = parentCategory?.id
            mDatabase.categoryDao.update(subCategory)
            updateFullNameOnDelete(subCategory, subCategory)
        }
    }
}
