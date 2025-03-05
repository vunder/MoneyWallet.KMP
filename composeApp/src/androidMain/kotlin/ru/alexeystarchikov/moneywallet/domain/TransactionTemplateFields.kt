package ru.alexeystarchikov.moneywallet.domain

data class TransactionTemplateFields(val value: Int) {
    operator fun plus(other: TransactionTemplateFields) =
        TransactionTemplateFields(this.value or other.value)

    operator fun minus(other: TransactionTemplateFields) =
        TransactionTemplateFields(this.value and other.value.inv())

    fun split(): List<TransactionTemplateFields> =
        (0..12)
            .map { TransactionTemplateFields(1 shl it) }
            .filter { this.contains(it) }

    operator fun contains(value: Int): Boolean = (this.value and value) == value
    operator fun contains(value: TransactionTemplateFields): Boolean =
        this.contains(value.value)

    companion object {
        val all = TransactionTemplateFields((0..3).sumOf { 1 shl it })

        val Receiver = TransactionTemplateFields(1 shl 0)
        val Project = TransactionTemplateFields(1 shl 1)
        val Tags = TransactionTemplateFields(1 shl 2)
        val Memo = TransactionTemplateFields(1 shl 3)
    }
}
