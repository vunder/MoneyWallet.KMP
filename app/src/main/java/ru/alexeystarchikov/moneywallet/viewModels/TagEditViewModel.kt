package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

@HiltViewModel
class TagEditViewModel @Inject internal constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private lateinit var tag: Tag
    private val _tagFlow = MutableStateFlow<Tag?>(null)
    private val _canSaveFlow = MutableStateFlow(false)

    val tagData = _tagFlow.asStateFlow()
    val canSave = _canSaveFlow.asStateFlow()

    fun edit(id: UUID? = null) {
        id?.let {
            tag = database.tagDao[id] ?: Tag()
        } ?: run {
            tag = Tag()
        }
        viewModelScope.launch {
            _tagFlow.emit(tag)
        }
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
        GlobalBus.post(DataChangeNotification("Tag", tag))
        return true
    }

    private fun raiseCanSave() {
        _canSaveFlow.update {
            tag.id.isEmpty() && tag.name.isNotBlank() || tag.id.isNotEmpty() && !database.tagDao.hasTag(
                tag.name
            )
        }
    }
}
