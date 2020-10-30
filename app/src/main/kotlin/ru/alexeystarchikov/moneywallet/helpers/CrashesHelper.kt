package ru.alexeystarchikov.moneywallet.helpers

import com.microsoft.appcenter.crashes.Crashes
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import okhttp3.Response
import retrofit2.HttpException
import java.util.*

object CrashesHelper {
    @JvmStatic
    fun logError(response: Response, source: String?) {
        logError(response, source, null as ErrorAttachmentLog?)
    }

    @JvmStatic
    fun logError(response: Response, source: String?, vararg attachments: ErrorAttachmentLog?) {
        val properties: MutableMap<String, String?> = HashMap()
        properties["Source"] = source
        properties["Url"] = response.request().url().toString()
        for (headerName in response.request().headers().names()) {
            properties["Header \"$headerName\""] = response.request().headers()[headerName]
        }
        properties["Response code"] = response.code().toString()
        var body: String? = null
        if (response.body() != null) {
            try {
                body = response.body()!!.string()
                properties["Response body"] = body
            } catch (e: Exception) {
                properties["Response body"] = "<Cannot read body>: $e"
            }
        }
        val throwable: Throwable = Exception("Request error")
        throwable.stackTrace = Thread.currentThread().stackTrace
        val logs = if (!body.isNullOrBlank()) {
            val content = ErrorAttachmentLog.attachmentWithText(body, "response.txt")
            attachments.filterNotNull().union(listOf(content))
        } else {
            attachments.filterNotNull()
        }
        Crashes.trackError(throwable, properties, logs)
    }

    @JvmStatic
    fun logError(throwable: Throwable?, source: String) {
        if (throwable is HttpException) {
            logError(throwable.response()!!.raw(), source)
        } else {
            val properties: MutableMap<String, String> = hashMapOf("Source" to source)
            Crashes.trackError(throwable, properties, null)
        }
    }
}
