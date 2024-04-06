package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Stable
import java.time.LocalDate
import java.time.YearMonth
import java.util.Date

@Stable
data class TransactionDate(
    /**
     * Year value
     * If null - current year
     */
    val year: Int?,

    val dayMonth: LocalDate,

    /**
     * Pre-formatted date
     */
    val dateText: String,

    /**
     * Pre-formatted time
     */
    val timeText: String,

    val value: Date
) {
    companion object {
        val Unknown = TransactionDate(null, LocalDate.now(), "", "", Date())
    }
}
