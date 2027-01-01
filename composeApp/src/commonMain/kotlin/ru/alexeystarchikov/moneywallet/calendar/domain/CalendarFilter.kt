package ru.alexeystarchikov.moneywallet.calendar.domain

import androidx.compose.runtime.Immutable
import kotlin.uuid.Uuid

/** What the Calendar page shows; no [accounts] means all of them */
@Immutable
data class CalendarFilter(
    val isDoneShown: Boolean = true,
    val isPlannedShown: Boolean = true,
    val types: Set<CalendarPaymentType> = CalendarPaymentType.entries.toSet(),
    val accounts: Set<Uuid> = emptySet()
) {
    val isActive: Boolean get() = this != CalendarFilter()

    fun matches(payment: CalendarPayment): Boolean =
        (if (payment.status == CalendarPaymentStatus.Done) isDoneShown else isPlannedShown) &&
            payment.type in types &&
            (accounts.isEmpty() || payment.accounts.any { it in accounts })
}
