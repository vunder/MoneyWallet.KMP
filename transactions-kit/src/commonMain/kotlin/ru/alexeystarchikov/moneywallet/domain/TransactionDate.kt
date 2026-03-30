package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime

@Immutable
@Serializable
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

    val value: LocalDateTime
) {
    companion object {
        val Unknown = TransactionDate(null, "", "", currentLocalDateTime())
    }
}
