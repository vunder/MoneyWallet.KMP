package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ScheduledTransactionHistoryViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private val _scheduleIdFlow = MutableStateFlow(emptyGuid())

    @OptIn(ExperimentalCoroutinesApi::class)
    val history
        get() = _scheduleIdFlow
            .filter { it.isNotEmpty() }
            .flatMapLatest { database.historyScheduledTransactionDao.getHistory(it) }
            .map { list ->
                list.mapIndexed { index, item ->
                    val prevItem = if (item.schedule.editMode == ScheduleEditHistory.EditAndExecute) {
                        // Skip all items before current EditAndExecute, including itself
                        // Then skip all EditAndExecute items since they do not have any changes in current schedule
                        list.drop(index + 1).dropWhile { it.schedule.editMode == ScheduleEditHistory.EditAndExecute }.firstOrNull()
                    } else {
                        if (index < (list.size - 1))
                            list[index + 1]
                        else
                            null
                    }
                    HistoryDataModel(item, prevItem)
                }
            }

    fun setScheduleId(id: UUID) = _scheduleIdFlow.update { id }
}
