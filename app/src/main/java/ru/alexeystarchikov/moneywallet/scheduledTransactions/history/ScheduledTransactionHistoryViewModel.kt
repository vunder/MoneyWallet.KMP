package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ScheduledTransactionHistoryViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private val scheduleIdFlow = MutableStateFlow(emptyGuid())

    val history
        get() = scheduleIdFlow
            .flatMapLatest { database.historyScheduledTransactionDao.getHistory(it) }
            .onEach { list ->
                val accounts = database.accountRepo.allWithCurrencyAndBalance.first()
                    .associateBy { it.account.id }
                val categories = database.categoryRepo.all.first().associateBy { it.id }
                val receivers = database.receiverDao.all.first().associateBy { it.id }
                val projects = database.projectDao.all.first().associateBy { it.id }
                list.forEach {
                    it.currency = accounts[it.schedule.accountId]?.currency ?: Currency()
                    it.otherCategory = categories[it.otherTransaction?.categoryId]
                    it.otherReceiver = receivers[it.otherTransaction?.receiverId]
                    it.otherProject = projects[it.otherTransaction?.projectId]
                    it.otherAccount = accounts[it.otherTransaction?.accountId]?.account
                    it.hasSplits = database.historyScheduledTransactionDao.hasSplits(it.schedule.id)
                }
            }

    fun setScheduleId(id: UUID) = scheduleIdFlow.update { id }
}
