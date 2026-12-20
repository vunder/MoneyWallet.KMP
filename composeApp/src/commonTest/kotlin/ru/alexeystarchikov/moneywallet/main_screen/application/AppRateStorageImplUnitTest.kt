package ru.alexeystarchikov.moneywallet.main_screen.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessorImplUnitTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class AppRateStorageImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var sut: AppRateStorageImpl

    @BeforeTest
    fun setup() {
        setupBase()
        sut = AppRateStorageImpl(dataStoreFactoryMock)
    }

    @Test
    fun `isFirstLaunch should be true by default`() = runTest {
        assertTrue(sut.isFirstLaunch())
    }

    @Test
    fun `isFirstLaunch should be true when android_rate_install_date is zero`() = runTest {
        dataStoreMock.edit {
            it[longPreferencesKey("android_rate_install_date")] = 0
        }

        assertTrue(sut.isFirstLaunch())
    }

    @Test
    fun `isFirstLaunch should be false when android_rate_install_date is none-zero`() = runTest {
        dataStoreMock.edit {
            it[longPreferencesKey("android_rate_install_date")] = 42
        }

        assertFalse(sut.isFirstLaunch())
    }

    @Test
    fun `getInstallDate should be zero by default`() = runTest {
        assertEquals(0, sut.getInstallDate())
    }

    @Test
    fun `getInstallDate should return value`() = runTest {
        dataStoreMock.edit {
            it[longPreferencesKey("android_rate_install_date")] = 42
        }

        assertEquals(42, sut.getInstallDate())
    }

    @Test
    fun `setInstallDate should set storage value`() = runTest {
        sut.setInstallDate()

        assertTrue(
            dataStoreMock.data.first().contains(longPreferencesKey("android_rate_install_date"))
        )
    }

    @Test
    fun `getLaunchTimes should be zero by default`() = runTest {
        assertEquals(0, sut.getLaunchTimes())
    }

    @Test
    fun `getLaunchTimes should return value`() = runTest {
        dataStoreMock.edit {
            it[intPreferencesKey("android_rate_launch_times")] = 42
        }

        assertEquals(42, sut.getLaunchTimes())
    }

    @Test
    fun `increaseLaunchTimes should increase storage value`() = runTest {
        dataStoreMock.edit {
            it[intPreferencesKey("android_rate_launch_times")] = 42
        }

        sut.increaseLaunchTimes()

        assertEquals(43, sut.getLaunchTimes())
    }

    @Test
    fun `getIsAgreeShowDialog should be true by default`() = runTest {
        assertTrue(sut.getIsAgreeShowDialog())
    }

    @Test
    fun `getIsAgreeShowDialog should have result from storage`() = runTest {
        listOf(true, false).forEach { value ->
            dataStoreMock.edit {
                it[booleanPreferencesKey("android_rate_is_agree_show_dialog")] = value
            }

            assertEquals(value, sut.getIsAgreeShowDialog())
        }
    }

    @Test
    fun `setAgreeShowDialog should set storage value`() = runTest {
        listOf(true, false).forEach { value ->
            sut.setAgreeShowDialog(value)

            assertEquals(
                value,
                dataStoreMock.data.first()[booleanPreferencesKey("android_rate_is_agree_show_dialog")]
            )
        }
    }

    @Test
    fun `getRemindInterval should be true zero default`() = runTest {
        assertEquals(0, sut.getRemindInterval())
    }

    @Test
    fun `setRemindInterval should remove android_rate_install_date`() = runTest {
        dataStoreMock.edit {
            it[longPreferencesKey("android_rate_install_date")] = 1
        }

        sut.setRemindInterval()

        assertFalse(
            dataStoreMock.data.first().contains(longPreferencesKey("android_rate_install_date"))
        )
    }

    @Test
    fun `rate dialog is decided at start although nothing has changed`() = runTest {
        val appRate = AppRateImpl(sut, mock { every { getTime() } returns 0L })

        assertEquals(false, withTimeoutOrNull(1.seconds) { appRate.shouldShowRateDialogFlow.first() })
    }

    @Test
    fun `setRemindInterval should add android_rate_remind_interval`() = runTest {
        sut.setRemindInterval()

        assertTrue(
            dataStoreMock.data.first().contains(longPreferencesKey("android_rate_remind_interval"))
        )
    }
}
