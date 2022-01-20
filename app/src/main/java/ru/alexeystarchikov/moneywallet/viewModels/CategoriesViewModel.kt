package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.LiveData
import androidx.lifecycle.Transformations
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

class CategoriesViewModel @Inject internal constructor(
    private val mDatabase: MoneyWalletDatabase,
    private val eventBus: EventBus
) : ViewModel() {
    private val mCategoriesTree: LiveData<List<Category>>
    private val mCategories: LiveData<MutableList<Category>> =
        mDatabase.categoryDao.all.map { it.toMutableList() }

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

    fun categoriesTree(): LiveData<List<Category>> {
        return mCategoriesTree
    }

    fun categories(): LiveData<MutableList<Category>> {
        return mCategories
    }

    //    public void add(String name) {
    //        mDatabase.getCategoryDao().add(new Category(name));
    //    }
    fun update(category: Category) {
        mDatabase.runInTransaction {
            val sourceCategory = mDatabase.categoryDao[category.id]
            mDatabase.categoryDao.update(category)
            if (sourceCategory!!.fullName != category.fullName) {
                updateFullNameOnDelete(category, category)
            }
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("Category", category)
            )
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
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("Category", category)
            )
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

    init {
        mCategoriesTree = Transformations.map(mCategories) { list ->
            val categories: MutableList<Category> = ArrayList(list.size)
            var i = 0
            while (i < list.size) {
                val category = list[i]
                if (category.parentId == null) {
                    list.remove(category)
                    fillCategories(list, categories, category, 0)
                } else {
                    ++i
                }
            }
            categories
        }
    }
}
