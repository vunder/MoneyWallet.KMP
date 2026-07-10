package ru.alexeystarchikov.moneywallet

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

sealed class UIText {
    data class Text(val value: String) : UIText()
    data class Resource(val value: StringResource, val formatArgs: List<Any>) :
        UIText() {
        constructor(value: StringResource, vararg formatArgs: Any) : this(
            value,
            formatArgs.toList()
        )
    }

    data object None : UIText()

    suspend fun getText(): String =
        when (this) {
            is Text -> value
            is Resource -> getString(value, *formatArgs.toTypedArray())
            is None -> ""
        }

    @Composable
    fun text(): String =
        when (this) {
            is Text -> value
            is Resource -> stringResource(value, *formatArgs.toTypedArray())
            is None -> ""
        }
}
