package ru.alexeystarchikov.moneywallet.accounts.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.koin.mp.KoinPlatform
import ru.alexeystarchikov.moneywallet.CrashLogger
import kotlin.math.abs
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account

/** Interest tier: annual [rate] (%) charged on the part of the balance from [from] up to the next tier */
@Serializable
data class InterestTier(val from: Double, val rate: Double)

/** Tiered rate: marginal (like tax brackets); a fixed rate is a single tier from 0 */
class InterestTiers(tiers: List<InterestTier>) {
    val tiers: List<InterestTier> = tiers.sortedBy { it.from }

    init {
        require(this.tiers.firstOrNull()?.from == 0.0) { "First interest tier must start at 0" }
    }

    val hasInterest: Boolean get() = tiers.any { abs(it.rate) > 1e-6 }

    /** Annual rate (%) actually earned on [balance]; null for zero or negative balance */
    fun effectiveRateFor(balance: BigDecimal): Double? =
        if (balance > BigDecimal.ZERO) yearlyInterest(balance).doubleValue(false) / balance.doubleValue(false) * 100 else null

    /** Interest for one year on [balance]; zero for zero or negative balance */
    fun yearlyInterest(balance: BigDecimal): BigDecimal {
        var result = BigDecimal.ZERO
        tiers.forEachIndexed { i, tier ->
            val from = BigDecimal.fromDouble(tier.from)
            val upper = tiers.getOrNull(i + 1)?.let { BigDecimal.fromDouble(it.from) }
            val top = if (upper != null && upper < balance) upper else balance
            if (top > from)
                result += (top - from) * BigDecimal.fromDouble(tier.rate / 100.0)
        }
        return result
    }

    /** Stores tiers into account additional info, keeping legacy fixed rate key for older clients */
    fun writeToAdditionalInfo(info: String?): String = AccountHelper.setValue(
        AccountHelper.setValue(info, Account.INTEREST_TIERS_INFO, Json.encodeToString(tiers)),
        Account.INTEREST_RATE_INFO,
        tiers.first().rate
    )

    fun formatRates(): String = tiers.joinToString(" / ") { formatRate(it.rate) + "%" }

    override fun equals(other: Any?) = other is InterestTiers && other.tiers == tiers
    override fun hashCode() = tiers.hashCode()
    override fun toString() = "InterestTiers($tiers)"

    companion object {
        fun fromAdditionalInfo(info: String?): InterestTiers {
            val json = AccountHelper.getValue(info, Account.INTEREST_TIERS_INFO, "")
            if (json.isNotBlank())
                runCatching { return InterestTiers(Json.decodeFromString<List<InterestTier>>(json)) }
                    .onFailure { e ->
                        // Fall back to legacy rate so interest keeps working, but report corrupt data
                        KoinPlatform.getKoinOrNull()?.getOrNull<CrashLogger>()
                            ?.logError(e, mutableMapOf("source" to "InterestTiers", "json" to json))
                    }
            return InterestTiers(listOf(InterestTier(0.0, AccountHelper.getValue(info, Account.INTEREST_RATE_INFO, 0.0))))
        }

        private fun formatRate(rate: Double): String =
            if (rate == rate.toLong().toDouble()) rate.toLong().toString() else rate.toString()
    }
}
