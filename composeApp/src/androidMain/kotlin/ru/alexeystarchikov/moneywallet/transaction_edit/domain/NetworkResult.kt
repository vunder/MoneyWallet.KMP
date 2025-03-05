package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.content.Context

sealed class NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>()

    data class Error(val error: Throwable? = null, val messageId: Int = 0)
        : NetworkResult<Nothing>() {
        fun getMessage(context: Context): String {
            val messageBuilder = StringBuilder(100)
            if (messageId > 0)
                messageBuilder.append(context.getString(messageId))
            if (error?.localizedMessage?.isNotBlank() == true) {
                if (messageBuilder.isNotEmpty())
                    messageBuilder.appendLine()
                messageBuilder.append(error.localizedMessage)
            }
            return messageBuilder.toString()
        }
    }

    override fun toString(): String {
        val sb = StringBuilder(300)
        sb.append("IsSuccess=${this is Success};")
        if (this is Success) {
            if (data != null)
                sb.append("Result type is ${data.javaClass.name};")
            else
                sb.append("Data is NULL;")
        } else {
            var level = 0
            var exception = (this as? Error)?.error
            while (exception != null) {
                sb.append("level=$level ")
                sb.append("type=${exception.javaClass.name} ")
                sb.append("message=${exception.message};")
                exception = exception.cause
                ++level
            }
        }

        return sb.toString()
    }
}
