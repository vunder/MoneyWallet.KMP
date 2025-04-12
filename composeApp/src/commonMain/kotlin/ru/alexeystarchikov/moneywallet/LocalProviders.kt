package ru.alexeystarchikov.moneywallet

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.staticCompositionLocalOf
import ru.alexeystarchikov.moneywallet.domain.SubscriptionHelper

val LocalSnackbarHostState =
    staticCompositionLocalOf<SnackbarHostState> { error("No SnackbarHostState provided") }

val LocalSubscriptionHelper =
    staticCompositionLocalOf<SubscriptionHelper> { error("No SubscriptionHelper provided") }
