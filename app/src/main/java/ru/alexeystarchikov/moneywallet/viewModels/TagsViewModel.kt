package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import javax.inject.Inject

class TagsViewModel @Inject internal constructor(
    private val database: MoneyWalletDatabase,
    private val eventBus: EventBus
) : ViewModel() {
    private val query = MutableStateFlow("")

    val tags: Flow<Map<String, List<Tag>>>
        get() = query
            .flatMapMerge {
                if (it.isBlank())
                    database.tagDao.observeAll()
                else
                    database.tagDao.queryAll(it)
            }
            .map {
                it.groupBy { x ->
                    if (Character.isLetter(x.name.first())) x.name.first().toString() else "#"
                }
            }

    suspend fun setQuery(text: String) {
        query.emit(text)
    }

    fun delete(tag: Tag) {
        database.runInTransaction {
            val dbTag = database.tagDao[tag.id] ?: return@runInTransaction
            database.tagDao.delete(dbTag)
            eventBus.publish(
                EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                DataChangeNotification("Tag", tag)
            )
        }
    }
}
