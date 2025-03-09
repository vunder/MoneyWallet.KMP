package ru.alexeystarchikov.moneywallet.domain

data class TransactionOperations(val value: Int) {
    operator fun plus(other: TransactionOperations) =
        TransactionOperations(this.value or other.value)

    operator fun minus(other: TransactionOperations) =
        TransactionOperations(this.value and other.value.inv())

    fun split(): List<TransactionOperations> =
        (0..12)
            .map { TransactionOperations(1 shl it) }
            .filter { this.contains(it) }

    operator fun contains(value: Int): Boolean = (this.value and value) == value
    operator fun contains(value: TransactionOperations): Boolean =
        this.contains(value.value)

    companion object {
        val None = TransactionOperations(0)
        val Confirm = TransactionOperations(1 shl 0)
        val Delete = TransactionOperations(1 shl 1)
        val Duplicate = TransactionOperations(1 shl 2)
        val Schedule = TransactionOperations(1 shl 3)
        val ClearReceiver = TransactionOperations(1 shl 4)
        val ChangeReceiver = TransactionOperations(1 shl 5)
        val ClearCategory = TransactionOperations(1 shl 6)
        val ChangeCategory = TransactionOperations(1 shl 7)
        val ClearProject = TransactionOperations(1 shl 8)
        val ChangeProject = TransactionOperations(1 shl 9)
        val ClearTags = TransactionOperations(1 shl 10)
        val ChangeTags = TransactionOperations(1 shl 11)
        val ClearLocation = TransactionOperations(1 shl 12)

        val DefaultSet = (Confirm
                + Delete
                + Duplicate
                + Schedule
                + ChangeReceiver
                + ChangeCategory
                + ChangeProject
                + ClearLocation)
    }
}
