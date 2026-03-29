package ru.alexeystarchikov.moneywallet

interface CrashLogger {
    fun d(source: String, message: String, props: Map<String, String>? = null)

    fun logError(
        throwable: Throwable,
        properties: MutableMap<String, String>
    )

    fun logError(throwable: Throwable, source: String) =
        logError(throwable, hashMapOf("Source" to source))

    fun logError(
        throwable: Throwable,
        source: String,
        properties: MutableMap<String, String>
    ) =
        logError(throwable, properties.apply { this["Source"] = source })
}
