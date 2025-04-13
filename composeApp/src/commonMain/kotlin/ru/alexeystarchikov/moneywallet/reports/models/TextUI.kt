package ru.alexeystarchikov.moneywallet.reports.models

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

sealed class TextUI {
    data class StringText(val value: String) : TextUI()
    data class ResText(val value: StringResource) : TextUI()

    suspend fun getText(): String =
        if (this is StringText)
            value
        else if (this is ResText)
            getString(value)
        else
            "???"

    @Composable
    fun text(): String =
        if (this is StringText)
            value
        else if (this is ResText)
            stringResource(value)
        else
            "???"
}