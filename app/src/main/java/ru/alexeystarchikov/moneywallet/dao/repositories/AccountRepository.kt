package ru.alexeystarchikov.moneywallet.dao.repositories

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.shareIn
import ru.alexeystarchikov.moneywallet.dao.AccountDao

class AccountRepository(private val mDao: AccountDao) {
    val all = mDao.all
        .shareIn(CoroutineScope(Dispatchers.IO), SharingStarted.Lazily, 1)

    val allWithCurrency = mDao.allWithCurrency()
        .shareIn(CoroutineScope(Dispatchers.IO), SharingStarted.Lazily, 1)

    val groupsWithDetails = mDao.groupsWithDetails()
        .shareIn(CoroutineScope(Dispatchers.IO), SharingStarted.Lazily, 1)
}
