package ru.alexeystarchikov.moneywallet.domain

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dev.jordond.connectivity.Connectivity
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import me.kosert.flowbus.GlobalBus
import okio.Path.Companion.toPath
import java.io.File
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds

class AppUpdateCheckTest {
    private val requested = mutableListOf<String>()

    // Same entry for both OSes so the test doesn't depend on the host.
    private fun slot(v: String, dir: String) =
        """{"windows":{"version":"$v","url":"$dir/$v"},"macos":{"version":"$v","url":"$dir/$v"}}"""

    private fun latest(release: String, beta: String) =
        """{"release":${slot(release, "r")},"beta":${slot(beta, "b")}}"""

    private suspend fun check(
        body: String?,
        beta: Boolean = false,
        connected: Boolean = true
    ): AppVersionUpdateSuggestion? {
        val engine = MockEngine { req ->
            requested += req.url.toString()
            if (body == null) respondError(HttpStatusCode.InternalServerError) else respond(body)
        }
        val connectivity = mock<Connectivity> {
            everySuspend { status() } returns
                    if (connected) Connectivity.Status.Connected(false) else Connectivity.Status.Disconnected
        }
        val file = File.createTempFile("updates", ".preferences_pb").apply { delete() }
        val factory = mock<DataStoreFactory> {
            every { create(any()) } calls {
                PreferenceDataStoreFactory.createWithPath(produceFile = { file.absolutePath.toPath() })
            }
        }
        val preference = UpdateChannelPreference(factory)
        preference.setBeta(beta)
        AppUpdateCheck(connectivity, HttpClient(engine), preference).apply { os = "macos" }.checkForUpdate()
        return withTimeoutOrNull(500.milliseconds) {
            GlobalBus.getFlow(AppVersionUpdateSuggestion::class).first()
        }
    }

    @BeforeTest
    fun reset() {
        GlobalBus.dropEvent(AppVersionUpdateSuggestion::class)
    }

    @Test
    fun readsOnlyLatestJson() = runTest {
        check(latest("0.0.1", "0.0.1"))
        assertEquals(listOf("https://money-wallet.net/files/Distro/latest.json"), requested)
    }

    @Test
    fun suggestsNewerReleaseUrl() = runTest {
        val s = check(latest("999.0.0", "999.1.0"))
        assertEquals("999.0.0", s?.newVersion)
        assertEquals("r/999.0.0", s?.url)
    }

    @Test
    fun betaChannelSuggestsNewerBeta() = runTest {
        assertEquals("b/999.1.0", check(latest("999.0.0", "999.1.0"), beta = true)?.url)
    }

    @Test
    fun noSuggestionWhenNotNewer() = runTest {
        assertNull(check(latest("0.0.1", "0.0.2"), beta = true))
    }

    @Test
    fun noRequestWhenOffline() = runTest {
        assertNull(check(latest("999.0.0", "999.0.0"), connected = false))
        assertEquals(emptyList(), requested)
    }

    @Test
    fun serverErrorIsIgnored() = runTest {
        assertNull(check(null))
    }
}
