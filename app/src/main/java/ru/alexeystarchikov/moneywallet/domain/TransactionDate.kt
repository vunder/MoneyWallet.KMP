package ru.alexeystarchikov.moneywallet.domain

import java.util.Date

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
