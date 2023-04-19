package ru.alexeystarchikov.moneywallet.dao.repositories

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.shareIn
import ru.alexeystarchikov.moneywallet.dao.AccountDao

class AccountRepository(dao: AccountDao) {
    val all = dao.all
        .shareIn(CoroutineScope(Dispatchers.IO), SharingStarted.Lazily, 1)

    val allWithCurrency = dao.allWithCurrency()
        .shareIn(CoroutineScope(Dispatchers.IO), SharingStarted.Lazily, 1)

    val groupsWithDetails = dao.groupsWithDetails()
//        .shareIn(CoroutineScope(Dispatchers.IO), SharingStarted.Lazily, 1)
}
