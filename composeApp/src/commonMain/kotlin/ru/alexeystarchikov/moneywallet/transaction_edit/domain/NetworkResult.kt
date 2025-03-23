package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

sealed class NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>()

    data class Error(val error: Throwable? = null, val messageId: StringResource? = null)
        : NetworkResult<Nothing>() {
        suspend fun getMessage(): String {
            val messageBuilder = StringBuilder(100)
            if (messageId != null)
                messageBuilder.append(getString(messageId))
            if (error?.localizedMessage?.isNotBlank() == true) {
                if (messageBuilder.isNotEmpty())
                    messageBuilder.appendLine()
                messageBuilder.append(error.localizedMessage)
            }
            return messageBuilder.toString()
        }

        @Composable
        fun getMessageComposable(): String {
            val messageBuilder = StringBuilder(100)
            if (messageId != null)
                messageBuilder.append(stringResource(messageId))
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
                sb.append("Result type is ${data::class.simpleName};")
            else
                sb.append("Data is NULL;")
        } else {
            var level = 0
            var exception = (this as? Error)?.error
            while (exception != null) {
                sb.append("level=$level ")
                sb.append("type=${exception::class.simpleName} ")
                sb.append("message=${exception.message};")
                exception = exception.cause
                ++level
            }
        }

        return sb.toString()
    }
}
