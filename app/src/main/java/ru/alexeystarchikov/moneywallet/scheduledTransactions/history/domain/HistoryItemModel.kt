package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain

import androidx.compose.runtime.Stable
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import java.math.BigDecimal
import java.util.Date
import java.util.UUID

//@Stable
data class HistoryItemModel(
    val id: String,
    val editMode: ScheduleEditHistory,
    val processingDateText: String,
    val receiverName: String?,
    val accountName: String,
    val amountText: String,
    val categoryName: String?,
    val projectName: String?,
    val memo: String?,
    val hasSplits: Boolean,
    val otherAccountName: String?,
    val type: ScheduleType,
    val repeatPeriod: Int?,
    val repeatCount: Int?,
    val nextPayDate: Date,
    val nextPayDateText: String,
    val payedCount: Int,
    val dateText: String = "",
    val isConfirmed: Boolean = false,
    val number: String? = null,
    val contact: String? = null,
    val isWorkingDaysOnly: Boolean = false,
    val isExecuteAutomatically: Boolean = false,
    val isGenerateNumber: Boolean = false,
    val isTransfer: Boolean = false,
    val amount: BigDecimal = BigDecimal.ZERO
)
