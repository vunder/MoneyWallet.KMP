package ru.alexeystarchikov.moneywallet.accounts.domain

import kotlinx.datetime.LocalDate
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.uuid.Uuid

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
    suspend operator fun invoke(accountId: Uuid, rate: Double, fromDate: LocalDate, toDate: LocalDate): BigDecimal
}