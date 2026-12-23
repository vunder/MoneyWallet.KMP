package ru.alexeystarchikov.moneywallet.dao

import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class Migration38Test : MigrationTestBase() {
    /** Migration38 must drop saved budget balances, which may belong to a wrong period, keeping the budgets */
    @Test
    fun migration38ResetsBudgetBalances() = runTest {
        helper.createDatabase(37).apply {
            execSQL(
                "INSERT INTO Budget (BudgetID, Name, Type, AmountLimit, StartDate, EndDate, Balance, BalanceLastUpdate) " +
                    "VALUES('${Uuid.random()}', 'Food', 2, '-100', 4, 3, '0', '2026-02-10T00:00')"
            )
            close()
        }

        helper.runMigrationsAndValidate(38, migrations).apply {
            assertEquals(1, query("SELECT COUNT(*) FROM Budget WHERE Name='Food' AND AmountLimit='-100' AND StartDate=4 AND EndDate=3"))
            assertEquals(1, query("SELECT COUNT(*) FROM Budget WHERE Balance IS NULL AND BalanceLastUpdate IS NULL"))
            close()
        }
    }
}
