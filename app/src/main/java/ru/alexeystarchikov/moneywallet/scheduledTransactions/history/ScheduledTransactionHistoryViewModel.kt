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
            .onEach {list ->
                val currencies = database.currencyRepo.observeAll.first().associateBy { it.id }
                list.forEach { it.currency = currencies[it.account.currencyId] ?: Currency() }
            }

    fun setScheduleId(id: UUID) = scheduleIdFlow.update { id }
}
