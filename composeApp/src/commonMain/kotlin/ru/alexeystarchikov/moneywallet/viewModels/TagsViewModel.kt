package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.SearchErrorHandler
import ru.alexeystarchikov.moneywallet.helpers.buildFtsQuery
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.toImmutableMap
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class TagsViewModel(
    private val database: IMoneyWalletDatabase,
    crashLogger: CrashLogger
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val searchErrorHandler = SearchErrorHandler(crashLogger, "TagsViewModel.tags")

    val tags = query
        .flatMapMerge {
            val fts = buildFtsQuery(it)
            if (fts == null)
                database.tagDao.allFlow()
            else
                with(searchErrorHandler) {
                    database.tagDao.queryAll(fts).catchSearchErrors(emptyList())
                }
        }
        .map {
            it.groupBy { x ->
                if (x.name.first().isLetter()) x.name.first().toString() else "#"
            }.toImmutableMap()
        }

    val tagsFlat = database.tagDao.allTagsFlow.map { it.toImmutableList() }

    fun setQuery(text: String) {
        query.update { text }
    }

    fun add(name: String) = viewModelScope.launch(Dispatchers.IO) {
        val tag = Tag(id = Uuid.new(), name = name)
        database.tagDao.addTag(tag)
        GlobalBus.post(DataChangeNotification("Tags", tag))
    }

    fun update(id: Uuid, name: String) = viewModelScope.launch(Dispatchers.IO) {
        val tag = Tag(id, name)
        database.tagDao.update(tag)
        GlobalBus.post(DataChangeNotification("Tags", tag))
    }

    fun delete(tag: Tag) = viewModelScope.launch(Dispatchers.IO) {
        database.runInTransaction {
            val dbTag = database.tagDao.get(tag.id) ?: return@runInTransaction
            database.tagDao.delete(dbTag)
            GlobalBus.post(DataChangeNotification("Tags", tag))
        }
    }
}
