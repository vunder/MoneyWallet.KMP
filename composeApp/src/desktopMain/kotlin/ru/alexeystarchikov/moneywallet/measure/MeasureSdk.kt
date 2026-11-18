package ru.alexeystarchikov.moneywallet.measure

import io.ktor.client.HttpClient
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.request
import io.ktor.util.collections.ConcurrentMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.domain.TraceSpan
import ru.alexeystarchikov.moneywallet.helpers.currentUtcDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import java.util.concurrent.ConcurrentLinkedDeque
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

@OptIn(FormatStringsInDatetimeFormats::class)
internal object MeasureSdk {
    private lateinit var httpClient: HttpClient
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        explicitNulls = false
    }
    private val baseUrl = BuildKonfig.MEASURE_URL.trimEnd('/')
    private val apiKey = BuildKonfig.MEASURE_KEY
    private var sessionId: String = ""
    private var sendAnalytics = false
    private var sendCrashes = false
    private val dateFormatter =
        LocalDateTime.Format {
            byUnicodePattern("uuuu-MM-dd'T'HH:mm:ss.SSSSSSSSS")
            char('Z')
        }
    private val memoryUsageItems = ConcurrentLinkedDeque<Pair<Long, MemoryUsageData>>()
    private val cpuUsageItems = ConcurrentLinkedDeque<Pair<Long, CpuUsageData>>()
    private val spanItems = ConcurrentLinkedDeque<SpanObject>()
    private var memoryMonitoringThread: Thread? = null
    private var cpuMonitoringThread: Thread? = null
    private var metricsSenderThread: Thread? = null

    fun setAnalytics(allowed: Boolean) {
        if (allowed) {
            if (sessionId.isEmpty()) {
                startSession()
            }
            startMetricsMonitoring()
        } else {
            // Sending pending memory events
            runBlocking {
                sendMetrics()
            }
            stopMetricsMonitoring()
            if (!sendCrashes) {
                sessionId = ""
            }
        }
        sendAnalytics = allowed
    }

    fun setCrashes(allowed: Boolean) {
        sendCrashes = allowed
        if (sendCrashes) {
            if (sessionId.isEmpty()) {
                startSession()
            }
        } else {
            // Sending pending memory events
            runBlocking {
                sendMetrics()
            }
            if (!sendAnalytics) {
                sessionId = ""
            }
        }
    }

    internal fun setHttpClient(client: HttpClient) {
        httpClient = client
    }

    private fun startSession() {
        if (!::httpClient.isInitialized)
            return

        sessionId = Uuid.new().toString()
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            val sessionStartEvent = createSessionsStartEvent()
            sendEventRequest(sessionStartEvent)
        }
    }

    fun sendCrashReport(error: Throwable, properties: Map<String, String>) {
        if (!::httpClient.isInitialized || !sendCrashes || sessionId.isEmpty())
            return

        val logs = mutableMapOf<String, String>()
        properties.filter { it.value.length > 126 }.forEach {
            logs["${it.key}.txt"] = it.value
        }
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            val event = createExceptionEvent(error, properties)
            sendEventRequest(event)
        }
    }

    fun sendScreenView(screen: String, properties: Map<String, String>) {
        if (!::httpClient.isInitialized || !sendAnalytics || sessionId.isEmpty())
            return

        val logs = mutableMapOf<String, String>()
        properties.filter { it.value.length > 126 }.forEach {
            logs["${it.key}.txt"] = it.value
        }
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            val event = createScreenEvent(screen, properties)
            sendEventRequest(event)
        }
    }

    fun sendAppForegroundEvent() {
        if (!::httpClient.isInitialized || !sendAnalytics || sessionId.isEmpty())
            return

        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            val event = createLifecycleAppEvent("foreground")
            sendEventRequest(event)
        }
    }

    fun sendAppBackgroundEvent() {
        if (!::httpClient.isInitialized || !sendAnalytics || sessionId.isEmpty())
            return

        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            val event = createLifecycleAppEvent("background")
            sendEventRequest(event)
        }
    }

    suspend fun sendAppExit() {
        stopMetricsMonitoring()
        if (!::httpClient.isInitialized || !sendAnalytics || sessionId.isEmpty())
            return

        val event = createExitAppEvent()
        sendEventRequest(event)
    }

    suspend fun sendMetrics() {
        if (!::httpClient.isInitialized || !sendAnalytics || sessionId.isEmpty()) {
            memoryUsageItems.clear()
            cpuUsageItems.clear()
            spanItems.clear()
            return
        }

        sendEventRequest()
    }

    fun startSpan(name: String): TraceSpan {
        val span = SpanObject(name)
        if (sendAnalytics)
            spanItems.push(span)
        return span
    }

    fun trackEvent(eventName: String, properties: Map<String, String>) {
        if (!::httpClient.isInitialized || !sendAnalytics || sessionId.isEmpty())
            return

        val logs = mutableMapOf<String, String>()
        properties.filter { it.value.length > 126 }.forEach {
            logs["${it.key}.txt"] = it.value
        }
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            val event = createCustomEvent(eventName, properties)
            sendEventRequest(event)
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
            sessionId = sessionId,
            timestamp = dateFormatter.format(currentUtcDateTime()),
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
            sessionId = sessionId,
            timestamp = dateFormatter.format(currentUtcDateTime()),
            userTriggered = true,
            attributes = createAttributes(),
            userAttributes = fillUserAttributes(properties)
        )

    private fun createCustomEvent(screen: String, properties: Map<String, String>): Event =
        Event(
            id = Uuid.new().toString(),
            type = "custom",
            custom = CustomEventData(name = screen),
            sessionId = sessionId,
            timestamp = dateFormatter.format(currentUtcDateTime()),
            userTriggered = true,
            attributes = createAttributes(),
            userAttributes = fillUserAttributes(properties)
        )

    private fun createSessionsStartEvent(): Event =
        Event(
            id = Uuid.new().toString(),
            type = "session_start",
            sessionId = sessionId,
            timestamp = dateFormatter.format(currentUtcDateTime()),
            userTriggered = false,
            attributes = createAttributes(),
            userAttributes = fillUserAttributes(emptyMap())
        )

    private fun createLifecycleAppEvent(type: String): Event =
        Event(
            id = Uuid.new().toString(),
            type = "lifecycle_app",
            lifecycleApp = LifecycleAppData(type),
            sessionId = sessionId,
            timestamp = dateFormatter.format(currentUtcDateTime()),
            userTriggered = true,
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
                processName = Thread.currentThread().name, //ProcessHandle.current().info().arguments().get().lastOrNull() ?: "unknown",
                pid = ProcessHandle.current().pid().toString(),
                timestamp = Clock.System.now().toEpochMilliseconds().toString()
            ),
            sessionId = sessionId,
            timestamp = dateFormatter.format(currentUtcDateTime()),
            userTriggered = true,
            attributes = createAttributes(),
            userAttributes = fillUserAttributes(emptyMap())
        )

    private fun createMetricsEvents(): List<Event> {
        val result = ArrayList<Event>()
        // Memory utilization data
        while (memoryUsageItems.isNotEmpty()) {
            val item = memoryUsageItems.pop()
            result.add(
                Event(
                    id = Uuid.new().toString(),
                    type = "memory_usage",
                    memoryUsage = item.second,
                    sessionId = sessionId,
                    timestamp = dateFormatter.format(
                        Instant.fromEpochMilliseconds(item.first)
                            .toLocalDateTime(TimeZone.UTC)
                    ),
                    userTriggered = false,
                    attributes = createAttributes(),
                    userAttributes = fillUserAttributes(emptyMap())
                )
            )
        }
        // CPU utilization data
        while (cpuUsageItems.isNotEmpty()) {
            val item = cpuUsageItems.pop()
            result.add(
                Event(
                    id = Uuid.new().toString(),
                    type = "cpu_usage",
                    cpuUsage = item.second,
                    sessionId = sessionId,
                    timestamp = dateFormatter.format(
                        Instant.fromEpochMilliseconds(item.first)
                            .toLocalDateTime(TimeZone.UTC)
                    ),
                    userTriggered = false,
                    attributes = createAttributes(),
                    userAttributes = fillUserAttributes(emptyMap()).sanitize()
                )
            )
        }
        return result
    }

    private fun Map<String, String>.sanitize(): Map<String, String> =
        map { kv ->
            if (kv.value.length > 255) kv.key to kv.value.substring(
                0,
                255
            ) else kv.key to kv.value
        }
            .associate { it }

    private fun createSpans(): List<Span> {
        val result = ArrayList<Span>()
        // Memory utilization data
        while (spanItems.isNotEmpty() && spanItems.peek().hasEnded()) {
            val item = spanItems.pop()
            result.add(item.toSpan(null))
            result.addAll(item.childrenToSpans())
        }
        return result
    }

    private fun SpanObject.toSpan(parentId: String?): Span =
        Span(
            name = this.name,
            traceId = this.traceId,
            spanId = this.id,
            parentId = parentId,
            sessionId = this@MeasureSdk.sessionId,
            startTime = dateFormatter.format(
                Instant.fromEpochMilliseconds(this.startTime)
                    .toLocalDateTime(TimeZone.UTC)
            ),
            endTime = dateFormatter.format(
                Instant.fromEpochMilliseconds(this.getStopTime())
                    .toLocalDateTime(TimeZone.UTC)
            ),
            duration = this.getDuration(),
            status = this.getStatus(),
            checkpoints = this.getCheckpoints().map {
                Checkpoint(
                    it.first, dateFormatter.format(
                        Instant.fromEpochMilliseconds(it.second)
                            .toLocalDateTime(TimeZone.UTC)
                    )
                )
            },
            attributes = createSpanAttributes(),
            userAttributes = serializeAttributes(this.getAttributes().ifEmpty { null })
        )

    private fun SpanObject.childrenToSpans(): List<Span> =
        this.getChildren().flatMap {
            listOf(it.toSpan(this.id)) + it.childrenToSpans()
        }

    private fun serializeAttributes(attributes: Map<String, Any>?): JsonObject? {
        if (attributes == null)
            return null

        val items = attributes.map {
            when (val v = it.value) {
                is String -> it.key to JsonPrimitive(v)
                is Int -> it.key to JsonPrimitive(v)
                is Double -> it.key to JsonPrimitive(v)
                is Boolean -> it.key to JsonPrimitive(v)
                else -> it.key to JsonPrimitive(v.toString())
            }
        }.toMap()

        return JsonObject(items)
    }

    private fun createHttpEvent(data: HttpData): Event =
        Event(
            id = Uuid.new().toString(),
            type = "http",
            http = data,
            sessionId = sessionId,
            timestamp = dateFormatter.format(currentUtcDateTime()),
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

    private fun createSpanAttributes(): SpanAttribute =
        SpanAttribute(
            installationId = Uuid.new().toString(),//installationId,
            appVersion = BuildKonfig.FullVersion,
            appBuild = BuildKonfig.VERSION_CODE.toString(),
            appId = BuildKonfig.APPLICATION_ID,
        )

    private fun fillUserAttributes(properties: Map<String, String>) = buildMap<String, String> {
        putAll(properties)

        put("os-name", System.getProperty("os.name"))
        put("os-version", System.getProperty("os.version"))
        put("os-arch", System.getProperty("os.arch"))
    }

    private suspend fun sendEventRequest(event: Event? = null) {
        val events = createMetricsEvents() + listOfNotNull(event)
        val spans = createSpans()
        if (events.isEmpty() && spans.isEmpty())
            return
        httpClient.put("$baseUrl/events") {
            setMeasureHeaders()
            setBody(json.encodeToString(EventRequest(events, spans)))
        }
    }

    private fun startMetricsMonitoring() {
        if (memoryMonitoringThread != null && memoryMonitoringThread?.isInterrupted == false)
            return

        memoryUsageItems.clear()
        cpuUsageItems.clear()
        memoryMonitoringThread =
            MemoryMonitoringThread(memoryUsageItems, DefaultMemoryReader(Runtime.getRuntime()))
        memoryMonitoringThread?.start()
//        cpuMonitoringThread = CpuMonitoringThread(cpuUsageItems, DefaultCpuReader())
//        cpuMonitoringThread?.start()
        metricsSenderThread = MetricsPeriodicSenderThread()
        metricsSenderThread?.start()
    }

    private fun stopMetricsMonitoring() {
        metricsSenderThread?.interrupt()
        metricsSenderThread = null
        memoryMonitoringThread?.interrupt()
        memoryMonitoringThread = null
        cpuMonitoringThread?.interrupt()
        cpuMonitoringThread = null
    }

    val InterceptorKtorPlugin = createClientPlugin("Measure") {
        val items = ConcurrentMap<Int, HttpData.Builder>()

        onRequest { request, content ->
            val url = request.url.buildString()
            if (!url.startsWith(baseUrl)
                && !url.startsWith("https://money-wallet.net/files/Distro/")
                && !url.startsWith("https://measure-ingest.money-wallet.net/")
            ) {
                val builder = HttpData.Builder().apply {
                    url(request.url.buildString())
                    method(request.method.value)
                    client("OkHttp")
                    requestHeaders(
                        request.headers.entries()
                            .associate { it.key to it.value.joinToString(";") }
                    )
                }
                items[request.hashCode()] = builder
            }
        }

        onResponse { response ->
            items[response.request.hashCode()]?.let { builder ->
                items.remove(response.request.hashCode())

                if (::httpClient.isInitialized && sendAnalytics && sessionId.isNotEmpty()) {
                    builder.statusCode(response.status.value)
                    builder.startTime(response.requestTime.timestamp)
                    builder.endTime(response.responseTime.timestamp)
                    builder.responseHeaders(
                        response.headers.entries()
                            .associate { it.key to it.value.joinToString(";") })

                    val data = builder.build()
                    sendEventRequest(createHttpEvent(data))
                }
            }
        }
    }
}
