package ru.alexeystarchikov.moneywallet.dao

import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class Migration41Test : MigrationTestBase() {
    /** Migration41 must rewrite FullName of every receiver according to the hierarchy */
    @Test
    fun migration41BuildsFullNameFromHierarchy() = runTest {
        helper.createDatabase(40).apply {
            fun add(id: String, name: String, parent: String?, fullName: String?) = execSQL(
                "INSERT INTO Receiver (ReceiverID, Name, FullName, ParentReceiverReceiverID) " +
                    "VALUES(x'$id', '$name', ${fullName?.let { "'$it'" }}, ${parent?.let { "x'$it'" }})"
            )
            // Children go before parents: the result must not depend on the row order
            add("03", "Desk", "02", null)
            add("02", "Shop", "01", "Old:Shop")
            add("01", "Mall", null, "Mall")
            add("04", "Orphan", "99", "Lost:Orphan")
            add("05", "CycleA", "06", null)
            add("06", "CycleB", "05", null)
            close()
        }

        helper.runMigrationsAndValidate(41, migrations).use {
            val fullNames = buildMap {
                it.prepare("SELECT Name, FullName FROM Receiver").use { row ->
                    while (row.step()) put(row.getText(0), if (row.isNull(1)) null else row.getText(1))
                }
            }
            assertEquals(
                mapOf<String, String?>(
                    "Mall" to "Mall",
                    "Shop" to "Mall:Shop",
                    "Desk" to "Mall:Shop:Desk",
                    "Orphan" to "Orphan",
                    "CycleA" to "CycleA",
                    "CycleB" to "CycleB"
                ),
                fullNames
            )
        }
    }
}
