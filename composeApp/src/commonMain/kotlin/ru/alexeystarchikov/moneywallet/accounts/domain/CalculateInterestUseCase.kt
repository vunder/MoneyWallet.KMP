package ru.alexeystarchikov.moneywallet.accounts.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlin.uuid.Uuid

/**
 * Calculates interest for the account for some time frame
 */
interface CalculateInterestUseCase {
    /**
     * @param accountId - Account identifier
     * @param tiers - Tiered annual interest rate
     * @param fromDate - Time frame begin
     * @param toDate - Time frame end
     */
    suspend operator fun invoke(accountId: Uuid, tiers: InterestTiers, fromDate: LocalDate, toDate: LocalDate): InterestResult
}

/** Interest earned over [days] days with the [averageBalance] daily balance */
data class InterestResult(val interest: BigDecimal, val averageBalance: BigDecimal, val days: Int) {
    /** Effective rate (%): interest / average daily balance * 365 / days; null when average balance <= 0 */
    val effectiveRate: Double?
        get() = if (days > 0 && averageBalance > BigDecimal.ZERO)
            interest.doubleValue(false) / averageBalance.doubleValue(false) * 365.0 / days * 100
        else null
}
