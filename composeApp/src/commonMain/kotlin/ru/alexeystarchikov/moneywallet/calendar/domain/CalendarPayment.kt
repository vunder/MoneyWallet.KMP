package ru.alexeystarchikov.moneywallet.calendar.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import kotlin.uuid.Uuid

enum class CalendarPaymentType { Income, Expense, Transfer }

enum class CalendarPaymentStatus { Done, Planned, Overdue }

/**
 * A completed transaction or one occurrence of a scheduled one; a transfer is one payment.
 * [id]: of the transaction or of the schedule. [amount]: in the main currency. [accounts]: both sides of a transfer.
 * [isNearest]: false for a later occurrence, which can't be executed, postponed or skipped yet.
 */
data class CalendarPayment(
    val id: Uuid,
    val date: LocalDateTime,
    val type: CalendarPaymentType,
    val status: CalendarPaymentStatus,
    val amount: BigDecimal,
    val accounts: Set<Uuid>,
    val isNearest: Boolean = false
)
