package ru.alexeystarchikov.moneywallet.domain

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
    val timeText: String
) {
    companion object {
        val Unknown = TransactionDate(null, "", "")
    }
}
