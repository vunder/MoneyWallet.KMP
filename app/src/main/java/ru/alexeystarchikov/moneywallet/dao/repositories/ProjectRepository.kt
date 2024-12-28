package ru.alexeystarchikov.moneywallet.dao.repositories

import ru.alexeystarchikov.moneywallet.dao.ProjectDao

class ProjectRepository(private val dao: ProjectDao) {
    val all by lazy {
        dao.all
//        .shareIn(CoroutineScope(Dispatchers.IO), SharingStarted.Lazily, 1)
    }
}
