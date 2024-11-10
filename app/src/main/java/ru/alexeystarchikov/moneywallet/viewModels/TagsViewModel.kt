package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.benasher44.uuid.Uuid
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import javax.inject.Inject

@HiltViewModel
class TagsViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private val query = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val tags = query
        .flatMapMerge {
            if (it.isBlank())
                database.tagDao.observeAll()
            else
                database.tagDao.queryAll(it)
        }
        .map {
            it.groupBy { x ->
                if (Character.isLetter(x.name.first())) x.name.first().toString() else "#"
            }.toImmutableMap()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentMapOf())

    val tagsFlat: Flow<List<String>> = database.tagDao.allTagsFlow

    fun setQuery(text: String) {
        query.update { text }
    }

    fun add(name: String) {
        val tag = Tag(name)
        database.tagDao.add(tag)
        GlobalBus.post(DataChangeNotification("Tag", tag))
    }

    fun update(id: Uuid, name: String) {
        val tag = Tag(id, name)
        database.tagDao.update(tag)
        GlobalBus.post(DataChangeNotification("Tag", tag))
    }

    fun delete(tag: Tag) {
        database.runInTransaction {
            val dbTag = database.tagDao[tag.id] ?: return@runInTransaction
            database.tagDao.delete(dbTag)
            GlobalBus.post(DataChangeNotification("Tag", tag))
        }
    }
}
