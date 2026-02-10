package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import dev.mokkery.MockMode
import dev.mokkery.mock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.models.Option
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

class AnalyticsPreferenceAccessorImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var appTracerConfiguratorMock: AppTracerConfigurator

    private lateinit var sut: AnalyticsPreferenceAccessorImpl

    @BeforeTest
    fun setup() {
        appTracerConfiguratorMock = mock(MockMode.autofill)

        sut = AnalyticsPreferenceAccessorImpl(dataStoreFactoryMock, appTracerConfiguratorMock)
    }

//    @Test
//    fun `restore should set value for crash report`() = runTest {
//        mapOf("true" to true, "false" to false).forEach { (stringValue, booleanValue) ->
//            sut.restore(listOf(Option("application.crashesenabled", stringValue)))
//
//            assertEquals(
//                booleanValue,
//                dataStoreMock.data.first()[booleanPreferencesKey("crash_reports_enabled")]
//                    ?: fail("Null value")
//            )
//        }
//    }
//
//    @Test
//    fun `restore should set value for analytics`() = runTest {
//        mapOf("true" to true, "false" to false).forEach { (stringValue, booleanValue) ->
//            sut.restore(listOf(Option("application.analyticsenabled", stringValue)))
//
//            assertEquals(
//                booleanValue,
//                dataStoreMock.data.first()[booleanPreferencesKey("analytics_enabled")]
//                    ?: fail("Null value")
//            )
//        }
//    }

    @Test
    fun `crashReportsFlow is true by default`() = runTest {
        assertTrue(sut.crashReportsFlow.first())
    }

    @Test
    fun `crashReportsFlow should trigger false when setting false value`() = runTest {
        sut.setCrashReports(false)

        assertFalse(sut.crashReportsFlow.first())
    }
}
