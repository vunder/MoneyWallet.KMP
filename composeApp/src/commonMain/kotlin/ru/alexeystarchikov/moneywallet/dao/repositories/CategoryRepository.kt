package ru.alexeystarchikov.moneywallet.dao.repositories

import ru.alexeystarchikov.moneywallet.dao.CategoryDao

class CategoryRepository(private val dao: CategoryDao) {
    val all by lazy {
        dao.all
//        .shareIn(CoroutineScope(Dispatchers.IO), SharingStarted.Lazily, 1)
    }
}
