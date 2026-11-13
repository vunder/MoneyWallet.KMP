package ru.alexeystarchikov.moneywallet.helpers

import androidx.compose.runtime.Composable

/** Provides composition locals the platform host normally supplies (e.g. UIViewController on iOS). */
@Composable
expect fun ProvideTestPlatformLocals(content: @Composable () -> Unit)
