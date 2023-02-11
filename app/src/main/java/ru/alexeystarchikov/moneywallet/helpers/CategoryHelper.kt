package ru.alexeystarchikov.moneywallet.helpers

import android.util.Log
import ru.alexeystarchikov.moneywallet.models.Category

object CategoryHelper {
    private val TAG = CategoryHelper::class.java.simpleName
    private const val MAX_PARENT_LEVEL = 128

    @JvmStatic
    fun getFullName(category: Category, categories: List<Category>): String {
        var categoryLocal: Category? = category
        val builder = StringBuilder(100)
        var level = 0
        while (categoryLocal != null) {
            builder.insert(0, categoryLocal.name)
            if (level > MAX_PARENT_LEVEL) {
                Log.e(TAG, "Reached maximum level for category id=" + categoryLocal.id + " fullname=" + categoryLocal.fullName)
                break
            }
            if (categoryLocal.parentId != null) {
                builder.insert(0, ":")
                ++level
                categoryLocal = categories.find { it.id == categoryLocal?.parentId }
//                for (i in categories.indices) {
//                    if (categories[i].id == categoryLocal?.parentId) {
//                        categoryLocal = categories[i]
//                        break
//                    }
//                }
            } else {
                categoryLocal = null
            }
        }
        return builder.toString()
    }
}
