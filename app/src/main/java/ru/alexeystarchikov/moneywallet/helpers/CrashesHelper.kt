package ru.alexeystarchikov.moneywallet.helpers

import android.util.Log
import com.microsoft.appcenter.crashes.Crashes
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import okhttp3.Response
import retrofit2.HttpException

object CrashesHelper {
    fun d(source: String, message: String, props: Map<String, String>? = null) {
        val exception = Exception(message)
        exception.stackTrace = Thread.currentThread().stackTrace
            .drop(2)
            .dropWhile { it.className == CrashesHelper::class.java.name }
            .toTypedArray()
        logError(exception, source, (props ?: emptyMap()).toMutableMap())
    }

    @JvmStatic
    suspend fun logError(response: HttpResponse, source: String) =
        logError(response, source, null as Map<String, String>?, null as ErrorAttachmentLog?)

    @JvmStatic
    fun logError(response: Response, source: String) =
        logError(response, source, null as Map<String, String>?, null as ErrorAttachmentLog?)

    @JvmStatic
    fun logError(response: Response, source: String, properties: Map<String, String>) =
        logError(response, source, properties, null as ErrorAttachmentLog?)

    @JvmStatic
    fun logError(response: Response, source: String, vararg attachments: ErrorAttachmentLog?) =
        logError(response, source, null as Map<String, String>?, *attachments)

    @JvmStatic
    fun logError(
        response: Response,
        source: String,
        additionalProperties: Map<String, String>?,
        vararg attachments: ErrorAttachmentLog?
    ) {
        val properties = hashMapOf("Source" to source).apply {
            fillDeviceProperties()
            additionalProperties?.let { putAll(it) }
        }
        val content = logResponse(response, properties)

        val throwable: Throwable = Exception("Request error")
        throwable.stackTrace = Thread.currentThread().stackTrace
            .drop(2)
            .dropWhile { it.className == CrashesHelper::class.java.name }
            .toTypedArray()
        val logs = if (content != null)
            attachments.filterNotNull().union(content)
        else
            attachments.filterNotNull()

        Log.e("CrashesHelper", "Logging response", throwable)
        Crashes.trackError(throwable, properties.filter { it.value.isNotBlank() }, logs)
    }

    @JvmStatic
    suspend fun logError(
        response: HttpResponse,
        source: String,
        additionalProperties: Map<String, String>?,
        vararg attachments: ErrorAttachmentLog?
    ) {
        val properties = hashMapOf("Source" to source).apply {
            fillDeviceProperties()
            additionalProperties?.let { putAll(it) }
        }
        val content = logResponse(response, properties)

        val throwable: Throwable = Exception("Request error")
        throwable.stackTrace = Thread.currentThread().stackTrace
            .drop(2)
            .dropWhile { it.className == CrashesHelper::class.java.name }
            .toTypedArray()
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
    fun logError(throwable: Throwable, properties: MutableMap<String, String>) =
        logError(throwable, properties, null)

    @JvmStatic
    fun logError(
        throwable: Throwable,
        properties: MutableMap<String, String>,
        vararg attachments: ErrorAttachmentLog?
    ) {
        properties.fillDeviceProperties()
        properties["localizedMessage"] = throwable.localizedMessage ?: ""
        properties["message"] = throwable.message ?: ""
        properties["cause"] = throwable.cause?.toString() ?: ""

        val logs = attachments.filterNotNull().toMutableList()
        val content =
            if (throwable is HttpException)
                logResponse(throwable.response()!!, properties)
            else
                null
        if (content != null)
            logs.addAll(content)

        properties.filter { it.value.length > 126 }.forEach {
            logs.add(ErrorAttachmentLog.attachmentWithText(it.value, "${it.key}.txt"))
        }

        Log.e("CrashesHelper", "Logging error: ${throwable.message}", throwable)
        Crashes.trackError(throwable, properties.filter { it.value.isNotBlank() }, logs)
    }

    private fun logResponse(
        response: Response,
        properties: MutableMap<String, String>
    ): List<ErrorAttachmentLog>? {
        response.logParams(properties)

        var responseBody = ""
        try {
            responseBody = response.body?.readString() ?: ""
            properties["Response body"] = responseBody
        } catch (e: Exception) {
            properties["Response body"] = "<Cannot read body>: $e"
        }
        var requestBody = ""
        if (response.request.body != null) {
            requestBody = response.request.readBodyString()
            properties["Request body"] = requestBody
        }
        return if (responseBody.isNotBlank() || requestBody.isNotBlank())
            listOfNotNull(
                if (requestBody.isNotBlank()) ErrorAttachmentLog.attachmentWithText(
                    requestBody,
                    "request.txt"
                ) else null,
                if (responseBody.isNotBlank()) ErrorAttachmentLog.attachmentWithText(
                    responseBody,
                    "response.txt"
                ) else null
            )
        else
            null
    }

    private suspend fun logResponse(
        response: HttpResponse,
        properties: MutableMap<String, String>
    ): List<ErrorAttachmentLog>? {
        response.logParams(properties)

        var responseBody = ""
        try {
            responseBody = response.bodyAsText()
            properties["Response body"] = responseBody
        } catch (e: Exception) {
            properties["Response body"] = "<Cannot read body>: $e"
        }
        var requestBody = ""
//        if (response.request.content != null) {
//            requestBody = response.request.content. r eadBodyString()
//            properties["Request body"] = requestBody
//        }
        return if (responseBody.isNotBlank() || requestBody.isNotBlank())
            listOfNotNull(
                if (requestBody.isNotBlank()) ErrorAttachmentLog.attachmentWithText(
                    requestBody,
                    "request.txt"
                ) else null,
                if (responseBody.isNotBlank()) ErrorAttachmentLog.attachmentWithText(
                    responseBody,
                    "response.txt"
                ) else null
            )
        else
            null
    }

    private fun <T> logResponse(
        response: retrofit2.Response<T>,
        properties: MutableMap<String, String>
    ): List<ErrorAttachmentLog>? {
        response.raw().logParams(properties)

        var responseBody = ""
        if (response.body() != null) {
            try {
                responseBody = response.errorBody()!!.readString()
                properties["Response body"] = responseBody
            } catch (e: Exception) {
                properties["Response body"] = "<Cannot read body>: $e"
            }
        }
        var errorResponseBody = ""
        if (response.errorBody() != null) {
            try {
                errorResponseBody = response.errorBody()!!.readString()
                properties["Error Response body"] = errorResponseBody
            } catch (e: Exception) {
                properties["Error Response body"] = "<Cannot read errorbody>: $e"
            }
        }
        var requestBody = ""
        if (response.raw().request.body != null) {
            properties["Request body size"] =
                response.raw().request.body?.contentLength()?.toString() ?: ""
            requestBody = response.raw().request.readBodyString()
            properties["Request body"] = requestBody
        }
        return if (responseBody.isNotBlank() || errorResponseBody.isNotBlank() || requestBody.isNotBlank())
            listOfNotNull(
                if (requestBody.isNotBlank()) ErrorAttachmentLog.attachmentWithText(
                    requestBody,
                    "request.txt"
                ) else null,
                if (responseBody.isNotBlank()) ErrorAttachmentLog.attachmentWithText(
                    responseBody,
                    "response.txt"
                ) else null,
                if (errorResponseBody.isNotBlank()) ErrorAttachmentLog.attachmentWithText(
                    errorResponseBody,
                    "response_error.txt"
                ) else null
            )
        else
            null
    }

    private fun Response.logParams(properties: MutableMap<String, String>) {
        properties["Url"] = this.request.url.toString()
        for (headerName in this.request.headers.names().filter { it != "Authorization" }) {
            properties["Header \"$headerName\""] = this.request.headers[headerName] ?: ""
        }
        properties["Response code"] = this.code.toString()
        properties["Request method"] = this.request.method
    }

    private fun HttpResponse.logParams(properties: MutableMap<String, String>) {
        properties["Url"] = this.request.url.toString()
        for (headerName in this.request.headers.names().filter { it != "Authorization" }) {
            properties["Header \"$headerName\""] = this.request.headers[headerName] ?: ""
        }
        properties["Response code"] = this.status.value.toString()
        properties["Response description"] = this.status.description
        properties["Request method"] = this.request.method.value
    }
}
