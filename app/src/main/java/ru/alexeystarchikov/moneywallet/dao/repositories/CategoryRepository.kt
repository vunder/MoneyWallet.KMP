package ru.alexeystarchikov.moneywallet.dao.repositories

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.shareIn
import ru.alexeystarchikov.moneywallet.dao.CategoryDao

class CategoryRepository(private val dao: CategoryDao) {
    val all by lazy {
        dao.all
//        .shareIn(CoroutineScope(Dispatchers.IO), SharingStarted.Lazily, 1)
    }
}
