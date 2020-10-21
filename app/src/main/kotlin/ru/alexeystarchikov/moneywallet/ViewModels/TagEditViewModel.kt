package ru.alexeystarchikov.moneywallet.ViewModels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Tag
import javax.inject.Inject

class TagEditViewModel @Inject internal constructor(private val database: MoneyWalletDatabase) : ViewModel() {
    private lateinit var tag: Tag
    private val _tagData = MutableLiveData<Tag>()
    private val _canSave = MutableLiveData<Boolean>()

    val tagData: LiveData<Tag>
        get() = _tagData
    val canSave: LiveData<Boolean>
        get() = _canSave

    fun edit(id: Int? = null) {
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

        if (tag.id == 0) {
            tag.id = database.tagDao.insert(tag).toInt()
        } else {
            database.tagDao.update(tag)
        }
        return true
    }

    private fun raiseCanSave() {
        _canSave.postValue(tag.id == 0 && tag.name.isNotBlank() || tag.id > 0 && !database.tagDao.hasTag(tag.name))
    }
}
