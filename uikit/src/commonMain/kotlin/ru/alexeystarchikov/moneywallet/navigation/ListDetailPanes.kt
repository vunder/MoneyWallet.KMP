package ru.alexeystarchikov.moneywallet.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

/**
 * Entry metadata for the list-detail layout on wide windows (see [rememberAppListDetailSceneStrategy]).
 * Entries of one list-detail `sceneKey` are shown side by side only when the list entry is right
 * below its detail entries in the back stack, so a detail opened directly (e.g. from a deep link)
 * stays full screen.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
object ListDetailPanes {
    private const val PANE_KEY = "ru.alexeystarchikov.moneywallet.navigation.ListDetailPane"

    private class Pane(val sceneKey: Any, val isList: Boolean, val needsDetail: Boolean = false)

    /**
     * @param detailPlaceholder shown next to the list while no detail is open; with `null` the list
     * stays full screen until a detail is opened
     */
    fun listPane(sceneKey: Any, detailPlaceholder: (@Composable () -> Unit)? = {}): Map<String, Any> =
        ListDetailSceneStrategy.listPane(sceneKey) { detailPlaceholder?.invoke() } +
            (PANE_KEY to Pane(sceneKey, isList = true, needsDetail = detailPlaceholder == null))

    fun detailPane(sceneKey: Any): Map<String, Any> =
        ListDetailSceneStrategy.detailPane(sceneKey) + (PANE_KEY to Pane(sceneKey, isList = false))

    fun extraPane(sceneKey: Any): Map<String, Any> =
        ListDetailSceneStrategy.extraPane(sceneKey) + (PANE_KEY to Pane(sceneKey, isList = false))

    /** Whether the top entries of the back stack ([metadata] of each entry) sit on their list entry. */
    fun hasListPane(metadata: List<Map<String, Any>>): Boolean {
        val sceneKey = (metadata.lastOrNull()?.get(PANE_KEY) as? Pane)?.sceneKey ?: return false
        for (index in metadata.indices.reversed()) {
            val pane = metadata[index][PANE_KEY] as? Pane
            if (pane == null || pane.sceneKey != sceneKey) return false
            if (pane.isList) return !pane.needsDetail || index < metadata.lastIndex
        }
        return false
    }
}

/**
 * Material list-detail scenes for entries marked with [ListDetailPanes]. On narrow windows it
 * yields to the next strategy, so phones keep one entry per screen. When [enabled] is false it
 * always yields, so every window shows one entry per screen.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun <T : Any> rememberAppListDetailSceneStrategy(enabled: Boolean = true): SceneStrategy<T> {
    // System back pops one entry at a time, as on phones
    val strategy = rememberListDetailSceneStrategy<T>(
        backNavigationBehavior = BackNavigationBehavior.PopUntilContentChange
    )
    return remember(strategy, enabled) { ListPaneRequiredSceneStrategy(strategy, enabled) }
}

/** Whether the window is wide enough for [rememberAppListDetailSceneStrategy] to show two panes. */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun listDetailHasTwoPanes(): Boolean =
    calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2()).maxHorizontalPartitions > 1

private class ListPaneRequiredSceneStrategy<T : Any>(
    private val strategy: SceneStrategy<T>,
    private val enabled: Boolean
) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? =
        if (enabled && ListDetailPanes.hasListPane(entries.map { it.metadata }))
            with(strategy) { calculateScene(entries) }
        else
            null
}
