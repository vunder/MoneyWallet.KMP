package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import javax.inject.Inject

class TagsViewModel @Inject internal constructor(database: MoneyWalletDatabase) : ViewModel() {
    val tags = database.tagDao.observeAll().map {
        it.groupBy { x ->
            if (Character.isLetter(x.name.first())) x.name.first().toString() else "#"
        }
    }.asLiveData()
}
