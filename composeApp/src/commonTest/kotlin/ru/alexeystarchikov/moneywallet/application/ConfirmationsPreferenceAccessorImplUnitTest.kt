package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.models.Option
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConfirmationsPreferenceAccessorImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var sut: ConfirmationsPreferenceAccessorImpl

    @BeforeTest
    fun setup() {
        setupBase()
        sut = ConfirmationsPreferenceAccessorImpl(dataStoreFactoryMock)
    }

    @Test
    fun `backup should put appexitconfirmation`() = runTest {
        mapOf("true" to true, "false" to false).forEach { (string, boolean) ->
            dataStoreMock.edit {
                it[booleanPreferencesKey("app_exit_confirmation")] = boolean
            }

            val result = sut.backup()

            assertNotNull(result.find { it.name == "application.appexitconfirmation" && it.value == string })
        }
    }

    @Test
    fun `backup should not put appexitconfirmation without value`() = runTest {
        dataStoreMock.edit {
            it[booleanPreferencesKey("foo")] = false
        }

        val result = sut.backup()

        assertNull(result.find { it.name == "application.appexitconfirmation" })
    }

    @Test
    fun `backup should put scheduleexecuteconfirmation`() = runTest {
        mapOf("true" to true, "false" to false).forEach { (string, boolean) ->
            dataStoreMock.edit {
                it[booleanPreferencesKey("schedule_execution_confirmation")] = boolean
            }

            val result = sut.backup()

            assertNotNull(result.find { it.name == "application.scheduleexecuteconfirmation" && it.value == string })
        }
    }

    @Test
    fun `backup should not put scheduleexecuteconfirmation without value`() = runTest {
        dataStoreMock.edit {
            it[booleanPreferencesKey("foo")] = true
        }

        val result = sut.backup()

        assertNull(result.find { it.name == "application.scheduleexecuteconfirmation" })
    }

    @Test
    fun `backup should put transactionchangescancellationconfirmation`() = runTest {
        mapOf("true" to true, "false" to false).forEach { (string, boolean) ->
            dataStoreMock.edit {
                it[booleanPreferencesKey("transaction_changes_cancellation_confirmation")] = boolean
            }

            val result = sut.backup()

            assertNotNull(result.find { it.name == "application.transactionchangescancellationconfirmation" && it.value == string })
        }
    }

    @Test
    fun `backup should not put transactionchangescancellationconfirmation without value`() =
        runTest {
            dataStoreMock.edit {
                it[booleanPreferencesKey("key")] = true
            }

            val result = sut.backup()

            assertNull(result.find { it.name == "application.transactionchangescancellationconfirmation" })
        }

    @Test
    fun `restore should but exit confirmation`() = runTest {
        mapOf("true" to true, "false" to false).forEach { (string, boolean) ->
            sut.restore(
                listOf(
                    Option(
                        name = "application.appexitconfirmation",
                        value = string
                    )
                )
            )

            assertEquals(boolean, sut.exitConfirmationFlow.first())
        }
    }

    @Test
    fun `restore should remove exit confirmation without value`() = runTest {
        dataStoreMock.edit {
            it[booleanPreferencesKey("transaction_changes_cancellation_confirmation")] = false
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
    fun `setExitConfirmation should change confirmation`() = runTest {
        listOf(false, true).forEach { flag ->
            sut.setExitConfirmation(flag)

            assertEquals(flag, sut.exitConfirmationFlow.first())
        }
    }

    @Test
    fun `setScheduledTransactionExecution should change schedule execution`() = runTest {
        listOf(false, true).forEach { flag ->
            sut.setScheduledTransactionExecution(flag)

            assertEquals(flag, sut.scheduledTransactionExecutionFlow.first())
        }
    }

    @Test
    fun `setConfirmChangesCancellation should change changes confirmation`() = runTest {
        listOf(false, true).forEach { flag ->
            sut.setConfirmChangesCancellation(flag)

            assertEquals(flag, sut.confirmChangesCancellationFlow.first())
        }
    }
}
