package ru.alexeystarchikov.moneywallet.measure

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.format.char
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.jvm.optionals.getOrDefault
import kotlin.time.Clock
import kotlin.uuid.Uuid

@OptIn(FormatStringsInDatetimeFormats::class)
internal object MeasureSdk {
    private lateinit var httpClient: HttpClient
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        explicitNulls = false
    }
    private var baseUrl: String = ""
    private var apiKey: String = ""
    private var session: String = ""
    private val formatter =
        LocalDateTime.Format {
            byUnicodePattern("uuuu-MM-dd'T'HH:mm:ss.SSSSSSSSS")
            char('Z')
        }

    fun init(url: String, key: String) {
        baseUrl = url
        apiKey = key
        session = Uuid.new().toString()
    }

    fun setHttpClient(client: HttpClient) {
        httpClient = client
        startSession()
    }

    fun startSession() {
        if (!::httpClient.isInitialized || baseUrl.isEmpty() || apiKey.isEmpty())
            return

        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            httpClient.put("$baseUrl/events") {
                setMeasureHeaders()
                val event = createSessionsStartEvent()
                setBody(json.encodeToString(EventRequest(listOf(event))))
            }
        }
    }

    fun sendCrashReport(error: Throwable, properties: Map<String, String>) {
        if (!::httpClient.isInitialized || baseUrl.isEmpty() || apiKey.isEmpty())
            return

        val logs = mutableMapOf<String, String>()
        properties.filter { it.value.length > 126 }.forEach {
            logs["${it.key}.txt"] = it.value
        }
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            httpClient.put("$baseUrl/events") {
                setMeasureHeaders()
                val event = createExceptionEvent(error, properties)
                setBody(json.encodeToString(EventRequest(listOf(event))))
            }
        }
    }

    fun sendScreenView(screen: String, properties: Map<String, String>) {
        if (!::httpClient.isInitialized || baseUrl.isEmpty() || apiKey.isEmpty())
            return

        val logs = mutableMapOf<String, String>()
        properties.filter { it.value.length > 126 }.forEach {
            logs["${it.key}.txt"] = it.value
        }
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            httpClient.put("$baseUrl/events") {
                setMeasureHeaders()
                val event = createScreenEvent(screen, properties)
                setBody(json.encodeToString(EventRequest(listOf(event))))
            }
        }
    }

    suspend fun sendAppExit() {
        if (!::httpClient.isInitialized || baseUrl.isEmpty() || apiKey.isEmpty())
            return

        httpClient.put("$baseUrl/events") {
            setMeasureHeaders()
            val event = createExitAppEvent()
            setBody(json.encodeToString(EventRequest(listOf(event))))
        }
    }

    private fun createExceptionEvent(error: Throwable, properties: Map<String, String>): Event =
        Event(
            id = Uuid.new().toString(),
            type = "exception",
            exception = ExceptionFactory.createMeasureException(
                error,
                true,
                Thread.currentThread(),
                true
            ),
            sessionId = session,
            timestamp = formatter.format(currentLocalDateTime()),
            userTriggered = false,
            attributes = createAttributes(),
            userAttributes = properties
        )

    private fun HttpRequestBuilder.setMeasureHeaders() {
        headers["Authorization"] = "Bearer $apiKey"
        headers["Content-Type"] = "application/json"
        headers["msr-req-id"] = Uuid.random().toString()
    }

    private fun createScreenEvent(screen: String, properties: Map<String, String>): Event =
        Event(
            id = Uuid.new().toString(),
            type = "screen_view",
            screenView = ScreenViewData(name = screen),
            sessionId = session,
            timestamp = formatter.format(currentLocalDateTime()),
            userTriggered = true,
            attributes = createAttributes(),
            userAttributes = fillUserAttributes(properties)
        )

    private fun createSessionsStartEvent(): Event =
        Event(
            id = Uuid.new().toString(),
            type = "session_start",
            sessionId = session,
            timestamp = formatter.format(currentLocalDateTime()),
            userTriggered = false,
            attributes = createAttributes(),
            userAttributes = fillUserAttributes(emptyMap())
        )

    private fun createExitAppEvent(): Event =
        Event(
            id = Uuid.new().toString(),
            type = "app_exit",
            appExit = ApplicationExitData(
                reason = "REASON_USER_REQUESTED",
                importance = "IMPORTANCE_FOREGROUND",
                processName = ProcessHandle.current().info().arguments()
                    .getOrDefault(arrayOf("unknown")).last(),
                pid = ProcessHandle.current().pid().toString(),
                timestamp = Clock.System.now().toEpochMilliseconds().toString()
            ),
            sessionId = session,
            timestamp = formatter.format(currentLocalDateTime()),
            userTriggered = true,
            attributes = createAttributes(),
            userAttributes = fillUserAttributes(emptyMap())
        )

    private fun createAttributes(): EventAttribute =
        EventAttribute(
            installationId = Uuid.new().toString(),
            appVersion = BuildKonfig.FullVersion,
            appBuild = BuildKonfig.VERSION_CODE.toString(),
            appId = BuildKonfig.APPLICATION_ID,
            threadName = Thread.currentThread().name
        )

    private fun fillUserAttributes(properties: Map<String, String>) = buildMap<String, String> {
        putAll(properties)

        put("os-name", System.getProperty("os.name"))
        put("os-version", System.getProperty("os.version"))
        put("os-arch", System.getProperty("os.arch"))
    }
}
