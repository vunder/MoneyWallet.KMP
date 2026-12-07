package ru.alexeystarchikov.moneywallet.accounts.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import io.ktor.client.statement.HttpResponse
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.CrashLogger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class InterestTiersUnitTest {
    private val tiered = InterestTiers(
        listOf(InterestTier(0.0, 5.0), InterestTier(100_000.0, 4.0), InterestTier(500_000.0, 2.0))
    )

    @Test
    fun yearlyInterestIsMarginalAcrossTiers() {
        assertEquals(26_180.0, tiered.yearlyInterest(BigDecimal.fromInt(759_000)).doubleValue(false), 1e-6)
    }

    @Test
    fun yearlyInterestIsZeroForZeroOrNegativeBalance() {
        assertEquals(0.0, tiered.yearlyInterest(BigDecimal.ZERO).doubleValue(false))
        assertEquals(0.0, tiered.yearlyInterest(BigDecimal.fromInt(-1000)).doubleValue(false))
    }

    @Test
    fun firstTierMustStartAtZero() {
        assertFailsWith<IllegalArgumentException> { InterestTiers(listOf(InterestTier(10.0, 5.0))) }
    }

    @Test
    fun tiersAreSortedByLowerBound() {
        val t = InterestTiers(listOf(InterestTier(100.0, 4.0), InterestTier(0.0, 5.0)))
        assertEquals(listOf(0.0, 100.0), t.tiers.map { it.from })
    }

    @Test
    fun legacyFixedRateIsReadAsSingleTierFromZero() {
        val t = InterestTiers.fromAdditionalInfo("${Account.INTEREST_RATE_INFO}=12&${Account.INCOME_TAX}=13")
        assertEquals(listOf(InterestTier(0.0, 12.0)), t.tiers)
    }

    @Test
    fun missingRateIsSingleZeroTier() {
        assertEquals(listOf(InterestTier(0.0, 0.0)), InterestTiers.fromAdditionalInfo(null).tiers)
    }

    @Test
    fun writeKeepsLegacyRateAndOtherKeysAndRoundTrips() {
        val info = tiered.writeToAdditionalInfo("${Account.INCOME_TAX}=13")
        assertEquals(13.0, AccountHelper.getValue(info, Account.INCOME_TAX, 0.0))
        assertEquals(5.0, AccountHelper.getValue(info, Account.INTEREST_RATE_INFO, 0.0))
        assertEquals(tiered, InterestTiers.fromAdditionalInfo(info))
    }

    @Test
    fun unreadableTiersFallBackToLegacyRateAndAreLogged() {
        val errors = mutableListOf<Throwable>()
        val logger = object : CrashLogger {
            override fun d(source: String, message: String, props: Map<String, String>?) {}
            override fun logError(throwable: Throwable, properties: MutableMap<String, String>) {
                errors += throwable
            }
            override suspend fun logError(response: HttpResponse, source: String, additionalProperties: Map<String, String>?) {}
        }
        startKoin { modules(module { single<CrashLogger> { logger } }) }
        try {
            val t = InterestTiers.fromAdditionalInfo("${Account.INTEREST_RATE_INFO}=7&${Account.INTEREST_TIERS_INFO}=[{\"from\":5.0,\"rate\":1.0}]")
            assertEquals(listOf(InterestTier(0.0, 7.0)), t.tiers)
            assertEquals(1, errors.size)
        } finally {
            stopKoin()
        }
    }

    @Test
    fun displayShowsAllRates() {
        assertEquals("5% / 4% / 2%", tiered.formatRates())
        assertEquals("4.5%", InterestTiers(listOf(InterestTier(0.0, 4.5))).formatRates())
    }

    @Test
    fun effectiveRateIsYearlyInterestOverBalance() {
        assertEquals(26_180.0 / 759_000 * 100, tiered.effectiveRateFor(BigDecimal.fromInt(759_000))!!, 1e-9)
        assertEquals(null, tiered.effectiveRateFor(BigDecimal.ZERO))
    }

    @Test
    fun hasInterestWhenAnyTierRateIsNonZero() {
        assertEquals(false, InterestTiers(listOf(InterestTier(0.0, 0.0))).hasInterest)
        assertEquals(true, InterestTiers(listOf(InterestTier(0.0, 0.0), InterestTier(10.0, 1.0))).hasInterest)
    }
}
