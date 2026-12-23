package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.models.Option
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DaysEnum
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DatabasePreferenceAccessorImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var sut: DatabasePreferenceAccessorImpl

    @BeforeTest
    fun setup() {
        setupBase()
        sut = DatabasePreferenceAccessorImpl(dataStoreFactoryMock)
    }

    @Test
    fun `backup should put autorundatabasecheck`() = runTest {
        mapOf("true" to true, "false" to false).forEach { (string, boolean) ->
            dataStoreMock.edit {
                it[booleanPreferencesKey("autorun_database_check")] = boolean
            }

            val result = sut.backup()

            assertNotNull(result.find { it.name == "application.autorundatabasecheck" && it.value == string })
        }
    }

    @Test
    fun `backup should not put appexitconfirmation without value`() = runTest {
        dataStoreMock.edit {
            it[booleanPreferencesKey("foo")] = false
        }

        val result = sut.backup()

        assertNull(result.find { it.name == "application.autorun_database_check" })
    }

    @Test
    fun `restore should put autoRunDatabaseCheck`() = runTest {
        mapOf("true" to true, "false" to false).forEach { (string, boolean) ->
            sut.restore(
                listOf(
                    Option(
                        name = "application.autorundatabasecheck",
                        value = string
                    )
                )
            )

            assertEquals(boolean, sut.autoRunDatabaseCheckFlow.first())
        }
    }

    @Test
    fun `restore should remove autoRunDatabaseCheck without value`() = runTest {
        dataStoreMock.edit {
            it[booleanPreferencesKey("autorun_database_check")] = false
        }

        sut.restore(
            listOf(
                Option(
                    name = "foo",
                    value = "string"
                )
            )
        )

        assertTrue(dataStoreMock.data.first().asMap().isEmpty())
    }

    @Test
    fun `setAutoBackup should change autoBackup`() = runTest {
        listOf(false, true).forEach { value ->
            sut.setAutoBackup(value)

            assertEquals(value, sut.autoBackupFlow.first())
        }
    }

    @Test
    fun `setAutoBackupPeriod should change period`() = runTest {
        DaysEnum.entries.forEach { value ->
            sut.setAutoBackupPeriod(value)

            assertEquals(value, sut.autoBackupPeriodFlow.first())
        }
    }

    @Test
    fun `setAutoBackupAuthProvider should change provider`() = runTest {
        CloudStorageAuthProvider.entries.forEach { value ->
            sut.setAutoBackupAuthProvider(value)

            assertEquals(value, sut.autoBackupAuthProviderFlow.first())
        }
    }

    @Test
    fun `setAutoRunDatabaseCheck should change autoRun`() = runTest {
        listOf(false, true).forEach { value ->
            sut.setAutoRunDatabaseCheck(value)

            assertEquals(value, sut.autoRunDatabaseCheckFlow.first())
        }
    }

    @Test
    fun `setResetDatabaseSettings should change autoRun`() = runTest {
        sut.setResetDatabaseSettings("foo-boo")

        assertEquals("foo-boo", sut.resetDatabaseSettingsFlow.first())
    }

    @Test
    fun `lastBackupDate should be null until a backup is recorded`() = runTest {
        assertNull(sut.lastBackupDateFlow.first())
    }

    @Test
    fun `setLastBackupDate should change lastBackupDate`() = runTest {
        listOf(
            LocalDateTime(2026, 12, 2, 10, 20, 30),
            LocalDateTime(2026, 12, 3, 0, 0)
        ).forEach { value ->
            sut.setLastBackupDate(value)

            assertEquals(value, sut.lastBackupDateFlow.first())
        }
    }

    @Test
    fun `lastBackupDate should be null when the stored value is unreadable`() = runTest {
        dataStoreMock.edit { it[stringPreferencesKey("last_backup_date")] = "foo" }

        assertNull(sut.lastBackupDateFlow.first())
    }

    @Test
    fun `restoring preferences keeps the last backup date`() = runTest {
        val date = LocalDateTime(2026, 12, 2, 10, 20, 30)
        sut.setLastBackupDate(date)

        sut.restore(emptyList())

        assertEquals(date, sut.lastBackupDateFlow.first())
    }

    @Test
    fun `changing auto backup period resets backup failures`() = runTest {
        sut.setAutoBackupFailures(2)

        sut.setAutoBackupPeriod(DaysEnum.`7days`)

        assertEquals(0, sut.autoBackupFailuresFlow.first())
    }

    @Test
    fun `changing auto backup cloud account resets backup failures`() = runTest {
        sut.setAutoBackupFailures(2)

        sut.setAutoBackupAuthProvider(sut.autoBackupAuthProviderFlow.first())

        assertEquals(0, sut.autoBackupFailuresFlow.first())
    }

    @Test
    fun `toggling auto backup resets backup failures`() = runTest {
        sut.setAutoBackupFailures(2)

        sut.setAutoBackup(true)

        assertEquals(0, sut.autoBackupFailuresFlow.first())
    }
}
