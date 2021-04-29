package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.os.Build
import android.util.Log
import com.google.android.gms.common.GoogleApiAvailability
import com.huawei.hms.api.HuaweiApiAvailability
import com.microsoft.appcenter.crashes.Crashes
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import okhttp3.Response
import okio.Buffer
import retrofit2.HttpException
import ru.alexeystarchikov.moneywallet.data.source.availability.EmuiDataSource
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

object CrashesHelper {
    @JvmStatic
    fun logError(response: Response, source: String) {
        logError(response, source, null as ErrorAttachmentLog?)
    }

    @JvmStatic
    fun logError(response: Response, source: String, vararg attachments: ErrorAttachmentLog?) {
        val properties = hashMapOf("Source" to source).apply { fillDeviceProperties() }
        val content = logResponse(response, properties)

        val throwable: Throwable = Exception("Request error")
        throwable.stackTrace = Thread.currentThread().stackTrace
        val logs = if (content != null)
            attachments.filterNotNull().union(content)
        else
            attachments.filterNotNull()

        Log.e("CrashesHelper", "Logging response", throwable)
        Crashes.trackError(throwable, properties.filter { it.value.isNotBlank() }, logs)
    }

    @JvmStatic
    fun logError(throwable: Throwable, source: String) {
        val properties = hashMapOf("Source" to source)
        logError(throwable, properties)
    }

    @JvmStatic
    fun logError(throwable: Throwable, source: String, properties: MutableMap<String, String>) {
        properties["Source"] = source
        logError(throwable, properties, null)
    }

    @JvmStatic
    fun logError(throwable: Throwable, properties: MutableMap<String, String>) {
        logError(throwable, properties, null)
    }

    @JvmStatic
    fun logError(throwable: Throwable, properties: MutableMap<String, String>, vararg attachments: ErrorAttachmentLog?) {
        properties.fillDeviceProperties()
        properties["localizedMessage"] = throwable.localizedMessage ?: ""
        properties["message"] = throwable.message ?: ""
        properties["cause"] = throwable.cause?.toString() ?: ""

        var content: List<ErrorAttachmentLog>? = null
        if (throwable is HttpException)
            content = logResponse(throwable.response()!!.raw(), properties)
        val logs = (if (content != null)
            attachments.filterNotNull().union(content).union(listOf(ErrorAttachmentLog.attachmentWithText(throwable.stackTraceToString(), "stackTraceToString.txt")))
        else
            attachments.filterNotNull()).toMutableList()

        properties.filter { it.value.length > 126 }.forEach {
            logs.add(ErrorAttachmentLog.attachmentWithText(it.value, "${it.key}.txt"))
        }

        Log.e("CrashesHelper", "Logging error", throwable)
        Crashes.trackError(throwable, properties.filter { it.value.isNotBlank() }, logs)
    }

    private fun logResponse(response: Response, properties: MutableMap<String, String>): List<ErrorAttachmentLog>? {
        properties["Url"] = response.request.url.toString()
        for (headerName in response.request.headers.names()) {
            properties["Header \"$headerName\""] = response.request.headers[headerName] ?: ""
        }
        properties["Response code"] = response.code.toString()

        var responseBody = ""
        if (response.body != null) {
            try {
                val source = response.body!!.source()
                source.request(Long.MAX_VALUE) // Buffer the entire body.
                val contentType = response.body!!.contentType()
                val charset: Charset = contentType?.charset(StandardCharsets.UTF_8) ?: StandardCharsets.UTF_8
                responseBody = source.buffer.clone().readString(charset)
                properties["Response body"] = responseBody
            } catch (e: Exception) {
                properties["Response body"] = "<Cannot read body>: $e"
            }
        }
        var requestBody = ""
        if (response.request.body != null) {
            val buffer = Buffer()
            response.request.body?.writeTo(buffer)
            requestBody = buffer.readUtf8()
            properties["Request body"] = requestBody
        }
        return if (responseBody.isNotBlank() || requestBody.isNotBlank())
            listOfNotNull(
                    if (requestBody.isNotBlank()) ErrorAttachmentLog.attachmentWithText(requestBody, "request.txt") else null,
                    if (responseBody.isNotBlank()) ErrorAttachmentLog.attachmentWithText(responseBody, "response.txt") else null
            )
        else
            null
    }

    private fun MutableMap<String, String>.fillDeviceProperties() {
        this["Device"] = "${Build.MANUFACTURER} ${Build.MODEL}"
        this["OSVersion"] = "Android ${Build.VERSION.CODENAME} ${Build.VERSION.RELEASE} ${Build.VERSION.SDK_INT}"
        this["EmuiApiLevel"] = EmuiDataSource().getEmuiApiLevel().blockingGet(-1).toString()
        this["GOOGLE_PLAY_SERVICES_PACKAGE"] = GoogleApiAvailability.GOOGLE_PLAY_SERVICES_PACKAGE
        this["GOOGLE_PLAY_STORE_PACKAGE"] = GoogleApiAvailability.GOOGLE_PLAY_STORE_PACKAGE
        this["GOOGLE_PLAY_SERVICES_VERSION_CODE"] = GoogleApiAvailability.GOOGLE_PLAY_SERVICES_VERSION_CODE.toString()
    }

    fun MutableMap<String, String>.fillOSProperties(context: Context) {
        this["EmuiApiLevel"] = EmuiDataSource().getEmuiApiLevel().blockingGet(-1).toString()
        this["InstallerPackageName"] = (context.packageManager.getInstallerPackageName(context.packageName)
                ?: "")
        this["isGooglePlayServicesAvailable"] = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context).toString()
        this["getClientVersion"] = GoogleApiAvailability.getInstance().getClientVersion(context).toString()
        this["GOOGLE_PLAY_SERVICES_PACKAGE"] = GoogleApiAvailability.GOOGLE_PLAY_SERVICES_PACKAGE
        this["GOOGLE_PLAY_STORE_PACKAGE"] = GoogleApiAvailability.GOOGLE_PLAY_STORE_PACKAGE
        this["GOOGLE_PLAY_SERVICES_VERSION_CODE"] = GoogleApiAvailability.GOOGLE_PLAY_SERVICES_VERSION_CODE.toString()
        this["isHuaweiMobileServicesAvailable"] = HuaweiApiAvailability.getInstance().isHuaweiMobileServicesAvailable(context).toString()
    }
}
