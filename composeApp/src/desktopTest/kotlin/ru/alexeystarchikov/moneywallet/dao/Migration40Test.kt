package ru.alexeystarchikov.moneywallet.dao

import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class Migration40Test : MigrationTestBase() {
    private val originalLocale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(originalLocale)

    /** Migration40 must save Sunday as 0 and fill empty days of weekly budgets with the locale's week */
    @Test
    fun migration40ConvertsWeeklyBudgetDays() = runTest {
        Locale.setDefault(Locale.US)
        val tables = listOf("Budget", "HistoryBudget")
        helper.createDatabase(39).apply {
            fun add(name: String, type: Int, start: Int?, end: Int?) {
                val id = Uuid.random()
                execSQL("INSERT INTO Budget (BudgetID, Name, Type, AmountLimit, StartDate, EndDate) VALUES('$id', '$name', $type, '-100', $start, $end)")
                execSQL("INSERT INTO HistoryBudget (Id, EditMode, BudgetId, Name, Type, AmountLimit, StartDate, EndDate) VALUES('${Uuid.random()}', 0, '$id', '$name', $type, '-100', $start, $end)")
            }
            add("FullWeek", 0, 1, 7)
            add("Sunday", 0, 7, 7)
            add("Workdays", 0, 1, 5)
            add("Converted", 0, 0, 6)
            add("Empty", 0, null, null)
            add("Monthly", 1, 7, 7)
            add("EmptyMonthly", 1, null, null)
            close()
        }

        helper.runMigrationsAndValidate(40, migrations).apply {
            tables.forEach { table ->
                val days = mutableMapOf<String, Pair<Int?, Int?>>()
                prepare("SELECT Name, StartDate, EndDate FROM $table").use {
                    fun day(index: Int) = if (it.isNull(index)) null else it.getInt(index)
                    while (it.step()) days[it.getText(0)] = day(1) to day(2)
                }
                assertEquals(
                    mapOf(
                        "FullWeek" to (1 to 0),
                        "Sunday" to (0 to 0),
                        "Workdays" to (1 to 5),
                        "Converted" to (0 to 6),
                        "Empty" to (0 to 6),
                        "Monthly" to (7 to 7),
                        "EmptyMonthly" to (null to null)
                    ),
                    days.toMap(),
                    table
                )
            }
            close()
        }
    }
}
