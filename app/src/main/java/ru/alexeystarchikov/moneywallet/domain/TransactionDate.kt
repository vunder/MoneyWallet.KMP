package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Stable
import java.util.Date

@Stable
data class TransactionDate(
    /**
     * Year value
     * If null - current year
     */
    val year: Int?,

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
        val Unknown = TransactionDate(null, "", "", Date())
    }
}
