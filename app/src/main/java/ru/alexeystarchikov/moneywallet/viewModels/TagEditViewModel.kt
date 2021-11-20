package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

class TagEditViewModel @Inject internal constructor(
    private val database: MoneyWalletDatabase,
    private val eventBus: EventBus
) : ViewModel() {
    private lateinit var tag: Tag
    private val _tagData = MutableLiveData<Tag>()
    private val _canSave = MutableLiveData<Boolean>()

    val tagData: LiveData<Tag>
        get() = _tagData
    val canSave: LiveData<Boolean>
        get() = _canSave

    fun edit(id: UUID? = null) {
        id?.let {
            tag = database.tagDao[id] ?: Tag()
        } ?: run {
            tag = Tag()
        }
        _tagData.postValue(tag)
        raiseCanSave()
    }

    fun setTagName(value: String) {
        tag.name = value
        raiseCanSave()
    }

    fun save(): Boolean {
        if (tag.name.isBlank())
            return false

        if (tag.id.isEmpty()) {
            database.tagDao.add(tag)
        } else {
            database.tagDao.update(tag)
        }
        eventBus.publish(
            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
            DataChangeNotification("Tag", tag)
        )
        return true
    }

    private fun raiseCanSave() {
        _canSave.postValue(
            tag.id.isEmpty() && tag.name.isNotBlank() || tag.id.isNotEmpty() && !database.tagDao.hasTag(
                tag.name
            )
        )
    }
}
