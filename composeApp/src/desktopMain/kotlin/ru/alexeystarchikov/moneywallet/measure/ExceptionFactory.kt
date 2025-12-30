package ru.alexeystarchikov.moneywallet.measure

object ExceptionFactory {
    /**
     * Creates [ExceptionData] from a [Throwable].
     *
     * @param throwable The [Throwable] to create the [ExceptionData] from.
     * @param handled Whether the exception was handled or not.
     */
    fun createMeasureException(
        throwable: Throwable,
        handled: Boolean,
        thread: Thread,
        foreground: Boolean,
    ): ExceptionData {
        val exceptions = mutableListOf<ExceptionUnit>()
        var error: Throwable? = throwable
        while (error != null) {
            val exception = ExceptionUnit(
                type = error.javaClass.name,
                message = error.message,
                frames = error.stackTrace.trimStackTrace().map {
                    Frame(
                        class_name = it.className,
                        method_name = it.methodName,
                        file_name = it.fileName,
                        line_num = it.lineNumber,
                    )
                },
            )
            exceptions.add(exception)
            error = error.cause
        }

        // Get stack trace for all threads.
        val allStackTraces = Thread.getAllStackTraces()
        val threads = mutableListOf<MeasureThread>()
        var count = 0
        for ((t, stackTrace) in allStackTraces) {
            if (t.name != thread.name && stackTrace.isNotEmpty() && count <= MAX_THREADS_IN_EXCEPTION) {
                val measureThread = MeasureThread(
                    name = t.name,
                    frames = stackTrace.trimStackTrace().map { stackTraceElement ->
                        Frame(
                            class_name = stackTraceElement.className,
                            method_name = stackTraceElement.methodName,
                            file_name = stackTraceElement.fileName,
                            line_num = stackTraceElement.lineNumber,
                        )
                    },
                )
                threads.add(measureThread)
            }
            count++
        }
        return ExceptionData(
            exceptions,
            threads = threads,
            handled = handled,
            foreground = foreground,
        )
    }
}

internal const val MAX_THREADS_IN_EXCEPTION = 16
private const val MAX_CONSECUTIVE_FRAME_REPEATS = 5
private const val MAX_FRAMES_IN_STACKTRACE = 64

internal fun Array<StackTraceElement>.trimStackTrace(
    maxRepeats: Int = MAX_CONSECUTIVE_FRAME_REPEATS,
    maxSize: Int = MAX_FRAMES_IN_STACKTRACE,
): Array<StackTraceElement> {
    val result = mutableListOf<StackTraceElement>()
    var currentElement: StackTraceElement? = null
    var currentCount = 0

    for (element in this) {
        if (element == currentElement) {
            currentCount++
            if (currentCount <= maxRepeats) {
                result.add(element)
            }
        } else {
            currentElement = element
            currentCount = 1
            result.add(element)
        }
    }

    // Check if the result list is larger than maxSize
    if (result.size > maxSize) {
        val middleIndex = result.size / 2
        val startIndex = middleIndex - maxSize / 2
        val endIndex = middleIndex + maxSize / 2
        result.subList(startIndex, endIndex).clear()
    }

    return result.toTypedArray()
}
