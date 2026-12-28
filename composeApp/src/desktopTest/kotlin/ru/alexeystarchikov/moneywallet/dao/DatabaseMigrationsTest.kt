package ru.alexeystarchikov.moneywallet.dao

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.DatabaseMigrations
import ru.alexeystarchikov.moneywallet.dao.migrations.AppMigrationBase
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DatabaseMigrationsTest {
    private val connection = BundledSQLiteDriver().open(":memory:")
    private val running get() = DatabaseMigrations.running.value

    @AfterTest
    fun tearDown() = connection.close()

    private fun migration(from: Int, body: () -> Unit) = object : AppMigrationBase(from, from + 1) {
        override fun doMigrate(connection: SQLiteConnection) = body()
    }

    @Test
    fun `migration is running only until it finishes`() = runTest {
        var during = emptyList<String>()

        migration(1) { during = running }.migrate(connection)

        assertEquals(listOf("1-2"), during)
        assertEquals(emptyList(), running)
    }

    @Test
    fun `failed migration is no longer running`() = runTest {
        var during = emptyList<String>()

        assertFailsWith<IllegalStateException> {
            migration(1) {
                during = running
                error("failed")
            }.migrate(connection)
        }

        assertEquals(listOf("1-2"), during)
        assertEquals(emptyList(), running)
    }

    /** The main and the work databases may migrate at the same time */
    @Test
    fun `finished migration leaves another one running`() = runTest {
        var afterFirst = emptyList<String>()

        migration(39) {
            runBlocking { migration(1) {}.migrate(connection) }
            afterFirst = running
        }.migrate(connection)

        assertEquals(listOf("39-40"), afterFirst)
        assertEquals(emptyList(), running)
    }
}
