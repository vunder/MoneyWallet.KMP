package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SynchronizationPreferenceAccessorImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var sut: SynchronizationPreferenceAccessorImpl

    @BeforeTest
    fun setup() {
        setupBase()
        sut = SynchronizationPreferenceAccessorImpl(dataStoreFactoryMock)
    }

    @Test
    fun `setEverShowedDataProcessing should set data store value`() = runTest {
        listOf(false, true).forEach { value ->
            sut.setEverShowedDataProcessing(value)

            assertEquals(value, dataStoreMock.data.first()[booleanPreferencesKey("ever_showed")])
        }
    }

    @Test
    fun `everShowedDataProcessing is false by default`() = runTest {
        assertFalse(sut.everShowedDataProcessing.first())
    }

    @Test
    fun `everShowedDataProcessing should return data store value`() = runTest {
        listOf(true, false).forEach { value ->
            dataStoreMock.edit {
                it[booleanPreferencesKey("ever_showed")] = value
            }

            assertEquals(value, sut.everShowedDataProcessing.first())
        }
    }

    @Test
    fun `setAuthProvider should set data store value`() = runTest {
        SyncAuthProvider.entries.forEach { value ->
            sut.setAuthProvider(value)

            assertEquals(
                value.name,
                dataStoreMock.data.first()[stringPreferencesKey("auth_provider")]
            )
        }
    }

    @Test
    fun `authProviderFlow is Microsoft by default`() = runTest {
        assertEquals(SyncAuthProvider.Microsoft, sut.authProviderFlow.first())
    }

    @Test
    fun `authProviderFlow should return data store value`() = runTest {
        SyncAuthProvider.entries.forEach { value ->
            dataStoreMock.edit {
                it[stringPreferencesKey("auth_provider")] = value.name
            }

            assertEquals(value, sut.authProviderFlow.first())
        }
    }

    @Test
    fun `autoSyncPeriodFlow should return data store value`() = runTest {
        mapOf(
            -1 to SyncPeriod.HalfHour,
            0 to SyncPeriod.Hour,
            1 to SyncPeriod.TwoHours,
            2 to SyncPeriod.FourHours,
            3 to SyncPeriod.EightHours
        ).forEach { (value, entry) ->
            dataStoreMock.edit {
                it[intPreferencesKey("auto_sync_period")] = value
            }

            assertEquals(entry, sut.autoSyncPeriodFlow.first())
        }
    }
}
