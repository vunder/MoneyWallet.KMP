package ru.alexeystarchikov.moneywallet.helpers

import androidx.compose.runtime.Composable

@Composable
actual fun ProvideTestPlatformLocals(content: @Composable () -> Unit) = content()
