package ru.alexeystarchikov.moneywallet.accounts.domain

import kotlinx.datetime.LocalDateTime
import java.math.BigDecimal
import java.util.UUID

/**
 * Calculates interest rate for the account for some time frame
 */
interface CalculateInterestUseCase {
    /**
     * @param accountId - Account identifier
     * @param rate - Annual interest rate
     * @param fromDate - Time frame begin
     * @param toDate - Time frame end
     */
    operator fun invoke(accountId: UUID, rate: Double, fromDate: LocalDateTime, toDate: LocalDateTime): BigDecimal
}