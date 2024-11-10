package ru.alexeystarchikov.moneywallet.accounts.domain

import com.benasher44.uuid.Uuid
import kotlinx.datetime.LocalDateTime
import java.math.BigDecimal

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
    operator fun invoke(accountId: Uuid, rate: Double, fromDate: LocalDateTime, toDate: LocalDateTime): BigDecimal
}