package ru.alexeystarchikov.moneywallet.dao

import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class Migration36Test : MigrationTestBase() {
    /** Migration36 must add one-time budget period columns keeping existing budgets */
    @Test
    fun migration36AddsBudgetPeriodColumns() = runTest {
        val budgetId = Uuid.random().toString()
        helper.createDatabase(35).apply {
            execSQL("INSERT INTO Budget (BudgetID, Name, Type, AmountLimit) VALUES('$budgetId', 'Food', 1, '-100')")
            execSQL("INSERT INTO HistoryBudget (Id, EditMode, BudgetId, Name, Type, AmountLimit) VALUES('${Uuid.random()}', 0, '$budgetId', 'Food', 1, '-100')")
            close()
        }

        helper.runMigrationsAndValidate(36, migrations).apply {
            assertEquals(1, query("SELECT COUNT(*) FROM Budget WHERE Name='Food' AND PeriodStart IS NULL AND PeriodEnd IS NULL"))
            assertEquals(1, query("SELECT COUNT(*) FROM HistoryBudget WHERE PeriodStart IS NULL AND PeriodEnd IS NULL"))
            execSQL("UPDATE Budget SET Type=3, PeriodStart='2026-05-10T00:00', PeriodEnd='2026-05-21T00:00'")
            assertEquals(1, query("SELECT COUNT(*) FROM Budget WHERE PeriodEnd>PeriodStart"))
            close()
        }
    }
}
