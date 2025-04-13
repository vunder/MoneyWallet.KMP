package ru.alexeystarchikov.moneywallet.reports.models

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

sealed class UIText {
    data class Text(val value: String) : UIText()
    data class Resource(val value: StringResource) : UIText()

    suspend fun getText(): String =
        when (this) {
            is Text -> value
            is Resource -> getString(value)
        }

    @Composable
    fun text(): String =
        when (this) {
            is Text -> value
            is Resource -> stringResource(value)
        }
}