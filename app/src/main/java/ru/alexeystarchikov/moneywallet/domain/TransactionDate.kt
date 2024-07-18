package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.util.Date

@Immutable
@Serializable
data class TransactionDate(
    /**
     * Year value
     * If null - current year
     */
    val year: Int?,

    @Serializable(with = LocalDateSerializer::class)
    val dayMonth: LocalDate,

    /**
     * Pre-formatted date
     */
    val dateText: String,

    /**
     * Pre-formatted time
     */
    val timeText: String,

    @Serializable(with = DateSerializer::class)
    val value: Date
) {
    companion object {
        val Unknown = TransactionDate(null, LocalDate.now(), "", "", Date())
    }
}
