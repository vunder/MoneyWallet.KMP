package ru.alexeystarchikov.moneywallet.navigation

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.ResizeMode.Companion.scaleToBounds
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigation3.ui.LocalNavAnimatedContentScope

/** Shared transition scope of the app's `NavDisplay`; `null` outside of it (previews, tests). */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/**
 * A [SharedTransitionLayout] whose scope is provided as [LocalSharedTransitionScope].
 * Pass the scope to `NavDisplay(sharedTransitionScope = this)` to animate [sharedNavBounds] between entries.
 */
@Composable
fun SharedNavTransitionLayout(
    modifier: Modifier = Modifier,
    content: @Composable SharedTransitionScope.() -> Unit
) {
    SharedTransitionLayout(modifier) {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            content()
        }
    }
}

/**
 * Moves and scales this element between `NavDisplay` entries that use the same [key].
 * The content keeps its own layout and is scaled, so texts of different sizes don't reflow.
 * Does nothing outside of [SharedNavTransitionLayout].
 */
@Composable
fun Modifier.sharedNavBounds(key: Any): Modifier {
    val sharedTransitionScope = LocalSharedTransitionScope.current ?: return this
    val animatedContentScope = LocalNavAnimatedContentScope.current
    return with(sharedTransitionScope) {
        this@sharedNavBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animatedContentScope,
            resizeMode = scaleToBounds()
        )
    }
}
