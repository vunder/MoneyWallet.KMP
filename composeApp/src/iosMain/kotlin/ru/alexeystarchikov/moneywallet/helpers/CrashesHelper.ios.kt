package ru.alexeystarchikov.moneywallet.helpers

import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.content.OutgoingContent
import platform.UIKit.UIDevice
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.application.trackErrorWithAppCenter
import ru.alexeystarchikov.moneywallet.application.trackErrorWithMeasure
import ru.alexeystarchikov.moneywallet.application.trackEventWithMeasure
import ru.alexeystarchikov.moneywallet.application.trackThrowableWithAppCenter
import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalNativeApi::class)
actual object CrashesHelper {
    actual fun d(source: String, message: String, props: Map<String, String>?) {
        val exception = Throwable(message)
        // TODO: get StackTrace
//        exception.stackTrace = Thread.currentThread().stackTrace
//            .drop(2)
//            .dropWhile { it.className == CrashesHelper::class.simpleName }
//            .toTypedArray()
        logError(exception, source, (props ?: emptyMap()).toMutableMap())
    }

    actual suspend fun logError(response: HttpResponse, source: String) =
        logError(response, source, null as Map<String, String>?)

    actual suspend fun logError(
        response: HttpResponse,
        source: String,
        additionalProperties: Map<String, String>?
    ) {
        val properties = hashMapOf("Source" to source).apply {
            fillDeviceProperties()
            additionalProperties?.let { putAll(it) }
        }
        val content = logResponse(response, properties)
//
        val throwable: Throwable = Exception("Request error")
        val logs = content

        Log.e("CrashesHelper", "Logging response", throwable)
        trackErrorWithAppCenter(
            throwable::class.qualifiedName ?: "",
            throwable.message ?: "",
            throwable.getStackTrace().toList(),
            properties.filter { it.value.isNotBlank() },
            logs
        )
        trackThrowableWithAppCenter(
            throwable,
            properties.filter { it.value.isNotBlank() },
            logs
        )
        trackErrorWithMeasure(
            throwable,
            properties.filter { it.value.isNotBlank() }
        )
        trackEventWithMeasure(
            "exception_details",
            properties.filter { it.value.isNotBlank() }.mapValues {
                if (it.value.length > 256) it.value.substring(0..255) else it.value
            }
        )
    }

    actual fun logError(throwable: Throwable, source: String) {
        val properties = hashMapOf("Source" to source)
        logError(throwable, properties)
    }

    actual fun logError(
        throwable: Throwable,
        source: String,
        properties: MutableMap<String, String>
    ) {
        properties["Source"] = source
        logError(throwable, properties)
    }

    actual fun logError(
        throwable: Throwable,
        properties: MutableMap<String, String>
    ) {
        properties.fillDeviceProperties()
        properties["message"] = throwable.message ?: ""
        properties["cause"] = throwable.cause?.toString() ?: ""

        val logs = mutableMapOf<String, String>()// attachments.filterNotNull().toMutableList()

        properties.filter { it.value.length > 126 }.forEach {
            logs["${it.key}.txt"] = it.value
        }

        Log.e("CrashesHelper", "Logging error ${throwable::class.qualifiedName}")
        Log.e(
            "CrashesHelper",
            properties.toList().joinToString("\n") { "${it.first}=${it.second}" })
        Log.e("CrashesHelper", "Logging error: ${throwable.message}", throwable)
        trackErrorWithAppCenter(
            throwable::class.qualifiedName ?: "",
            throwable.message ?: "",
            throwable.getStackTrace().toList(),
            properties.filter { it.value.isNotBlank() },
            logs
        )
        trackThrowableWithAppCenter(
            throwable,
            properties.filter { it.value.isNotBlank() },
            logs
        )
        trackErrorWithMeasure(
            throwable,
            properties.filter { it.value.isNotBlank() }
        )
        trackEventWithMeasure(
            "exception_details",
            properties.filter { it.value.isNotBlank() }.mapValues {
                if (it.value.length > 256) it.value.substring(0..255) else it.value
            }
        )
    }

    private suspend fun logResponse(
        response: HttpResponse,
        properties: MutableMap<String, String>
    ): Map<String, String>? {
        response.logParams(properties)

        var responseBody = ""
        try {
            responseBody = response.bodyAsText()
            properties["Response body"] = responseBody
        } catch (e: Exception) {
            properties["Response body"] = "<Cannot read body>: $e"
        }
        var requestBody = ""
        if (response.request.content is OutgoingContent.ByteArrayContent) {
            requestBody = (response.request.content as OutgoingContent.ByteArrayContent).bytes()
                .decodeToString()
            properties["Request body"] = requestBody
        }
        return if (responseBody.isNotBlank() || requestBody.isNotBlank())
            mapOf(
                "request.txt" to requestBody,
                "response.txt" to responseBody
            ).filter { it.value.isNotBlank() }
        else
            null
    }

    private fun HttpResponse.logParams(properties: MutableMap<String, String>) {
        properties["Url"] = this.request.url.toString()
        for (headerName in this.request.headers.names()) {
            val headerValue = this.request.headers[headerName] ?: ""
            val value = if (headerName == "Authorization") {
                headerValue.split(' ').let {
                    if (it.size > 1)
                        it[1].substring(0, 10) + "*"
                    else if (headerValue.length > 3)
                        headerValue.substring(0, 10) + "*"
                    else
                        headerValue
                }
            } else
                headerValue
            properties["Header \"$headerName\""] = value
        }
        properties["Response code"] = this.status.value.toString()
        properties["Response description"] = this.status.description
        properties["Request method"] = this.request.method.value
    }
}

internal fun MutableMap<String, String>.fillDeviceProperties() {
    this["StoreFlavor"] = ru.alexeystarchikov.moneywallet.BuildKonfig.FLAVOR


    this["DeviceName"] = UIDevice.currentDevice.name
    this["DeviceDescription"] = UIDevice.currentDevice.description ?: ""
    this["DeviceModel"] = UIDevice.currentDevice.model
    this["DeviceLocalizedModel"] = UIDevice.currentDevice.localizedModel
    this["DeviceSystemName"] = UIDevice.currentDevice.systemName
    this["DeviceSystemVersion"] = UIDevice.currentDevice.systemVersion
}
