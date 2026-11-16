package ru.alexeystarchikov.moneywallet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshotFlow
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

/**
 * The app's back stack, saved across configuration changes and process death. When created, it
 * starts at the main screen with the target of [deepLink] (if any) on top.
 */
@Composable
fun rememberAppBackStack(deepLink: String? = null): NavBackStack<NavKey> =
    rememberNavBackStack(navSavedStateConfig, *DeepLinkParser.initialBackStack(deepLink).toTypedArray())

/** Emits the top entry of [backStack] every time a different entry gets on top. */
fun topEntries(backStack: List<NavKey>): Flow<NavKey> =
    snapshotFlow { backStack.lastOrNull() }
        .filterNotNull()
        .distinctUntilChanged { old, new -> old === new }
