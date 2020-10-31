package ru.alexeystarchikov.moneywallet.helpers

import com.microsoft.appcenter.crashes.Crashes
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import okhttp3.Response
import retrofit2.HttpException

object CrashesHelper {
    @JvmStatic
    fun logError(response: Response, source: String?) {
        logError(response, source, null as ErrorAttachmentLog?)
    }

    @JvmStatic
    fun logError(response: Response, source: String?, vararg attachments: ErrorAttachmentLog?) {
        val properties: MutableMap<String, String?> = hashMapOf("Source" to source)
        val content = logResponse(response, properties)

        val throwable: Throwable = Exception("Request error")
        throwable.stackTrace = Thread.currentThread().stackTrace
        val logs = if (content != null)
            attachments.filterNotNull().union(listOf(content))
        else
            attachments.filterNotNull()

        Crashes.trackError(throwable, properties, logs)
    }

    @JvmStatic
    fun logError(throwable: Throwable?, source: String) {
        val properties: MutableMap<String, String?> = hashMapOf("Source" to source)
        var content: ErrorAttachmentLog? = null
        if (throwable is HttpException)
            content = logResponse(throwable.response()!!.raw(), properties)
        Crashes.trackError(throwable, properties, listOfNotNull(content))
    }

    private fun logResponse(response: Response, properties: MutableMap<String, String?>): ErrorAttachmentLog? {
        properties["Url"] = response.request().url().toString()
        for (headerName in response.request().headers().names()) {
            properties["Header \"$headerName\""] = response.request().headers()[headerName]
        }
        properties["Response code"] = response.code().toString()

        var body: String? = null
        if (response.body() != null) {
            try {
                body = response.body()!!.toString()
                properties["Response body"] = body
            } catch (e: Exception) {
                properties["Response body"] = "<Cannot read body>: $e"
            }
        }
        return if (!body.isNullOrBlank())
            ErrorAttachmentLog.attachmentWithText(body, "response.txt")
        else
            null
    }
}
