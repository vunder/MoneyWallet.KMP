package ru.alexeystarchikov.moneywallet.dao

import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid
import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTier
import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTiers
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account

class Migration37Test : MigrationTestBase() {
    /** Migration37 must convert legacy fixed InterestRate into a single tier from 0, keeping the legacy key */
    @Test
    fun migration37ConvertsFixedRateToSingleTier() = runTest {
        val currencyId = Uuid.random()
        helper.createDatabase(36).apply {
            fun add(name: String, info: String?) = execSQL(
                "INSERT INTO Account (AccountID, Name, Type, CurrencyCurrencyID, IsOpen, ConsiderBalance, AdditionalInfo) " +
                    "VALUES('${Uuid.random()}', '$name', 1, '$currencyId', 1, 1, ${info?.let { "'$it'" } ?: "NULL"})"
            )
            add("Rate", "IncomeTax=13&InterestRate=12.5")
            add("NoRate", "IncomeTax=13")
            add("Null", null)
            close()
        }

        helper.runMigrationsAndValidate(37, migrations).apply {
            val infos = mutableMapOf<String, String?>()
            prepare("SELECT Name, AdditionalInfo FROM Account").use {
                while (it.step()) infos[it.getText(0)] = if (it.isNull(1)) null else it.getText(1)
            }
            close()

            val rate = infos["Rate"]
            assertEquals(InterestTiers(listOf(InterestTier(0.0, 12.5))), InterestTiers.fromAdditionalInfo(rate))
            val tiersOnly = AccountHelper.setValue(rate, Account.INTEREST_RATE_INFO, null)
            assertEquals(InterestTiers(listOf(InterestTier(0.0, 12.5))), InterestTiers.fromAdditionalInfo(tiersOnly), "tiers key missing: $rate")
            assertEquals(12.5, AccountHelper.getValue(rate, Account.INTEREST_RATE_INFO, 0.0))
            assertEquals(13.0, AccountHelper.getValue(rate, Account.INCOME_TAX, 0.0))
            assertEquals("IncomeTax=13", infos["NoRate"])
            assertEquals(null, infos["Null"])
        }
    }
}
