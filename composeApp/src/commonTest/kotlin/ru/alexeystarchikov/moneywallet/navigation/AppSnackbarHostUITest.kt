package ru.alexeystarchikov.moneywallet.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import ru.alexeystarchikov.moneywallet.AppSnackbarHost
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.rememberSnackbarPaneNavEntryDecorator
import kotlin.test.Test

private data object SnackList : NavKey
private data object SnackDetail : NavKey
private data object SnackDetailWithoutHost : NavKey
private data object SnackDialog : NavKey

private const val MESSAGE = "message"
private const val PANES = "panes"
private const val FADE_MILLIS = 700

@OptIn(ExperimentalTestApi::class)
class AppSnackbarHostUITest {
    private val backStack = mutableStateListOf<NavKey>(SnackList)
    private val twoPanes = mutableStateOf(true)

    @Composable
    private fun Pane(tag: String, hasHost: Boolean = true) {
        Scaffold(
            modifier = Modifier.testTag(tag),
            snackbarHost = { if (hasHost) AppSnackbarHost() }
        ) { Box(Modifier.fillMaxSize()) }
    }

    /** Shows [MESSAGE] over the panes of [keys], opened on top of the list */
    private fun ComposeUiTest.showMessageOver(vararg keys: NavKey) {
        backStack.addAll(keys)
        setContent {
            val hostState = remember { SnackbarHostState() }
            LaunchedEffect(Unit) {
                hostState.showSnackbar(MESSAGE, duration = SnackbarDuration.Indefinite)
            }
            CompositionLocalProvider(LocalSnackbarHostState provides hostState) {
                NavDisplay(
                    backStack = backStack,
                    onBack = { backStack.removeLastOrNull() },
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberSnackbarPaneNavEntryDecorator(backStack)
                    ),
                    sceneStrategies = listOf(
                        rememberAppListDetailSceneStrategy(twoPanes.value),
                        DialogSceneStrategy()
                    ),
                    // As the app: a closed entry stays on the screen until it fades out
                    popTransitionSpec = { fadeIn(tween(FADE_MILLIS)) togetherWith fadeOut(tween(FADE_MILLIS)) },
                    entryProvider = remember {
                        entryProvider {
                            // As accounts: the list is full screen until a detail is opened
                            entry<SnackList>(
                                metadata = ListDetailPanes.listPane(PANES, detailPlaceholder = null)
                            ) { Pane("list") }
                            entry<SnackDetail>(metadata = ListDetailPanes.detailPane(PANES)) { Pane("detail") }
                            entry<SnackDetailWithoutHost>(metadata = ListDetailPanes.detailPane(PANES)) {
                                Pane("detail", hasHost = false)
                            }
                            entry<SnackDialog>(metadata = DialogSceneStrategy.dialog()) { Text("dialog") }
                        }
                    }
                )
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.assertMessageOnlyIn(tag: String) {
        onAllNodesWithText(MESSAGE).assertCountEquals(1)
        onNode(hasText(MESSAGE) and hasAnyAncestor(hasTestTag(tag))).assertIsDisplayed()
    }

    @Test
    fun messageIsShownOnlyInTheTopPane() = runComposeUiTest {
        showMessageOver(SnackDetail)

        onNodeWithTag("list").assertIsDisplayed()
        assertMessageOnlyIn("detail")
    }

    @Test
    fun messageIsShownInThePaneBelowWhenTheTopPaneHasNoHost() = runComposeUiTest {
        showMessageOver(SnackDetailWithoutHost)

        onNodeWithTag("detail").assertIsDisplayed()
        assertMessageOnlyIn("list")
    }

    @Test
    fun dialogDoesNotHideTheMessage() = runComposeUiTest {
        showMessageOver(SnackDetail, SnackDialog)

        onNode(hasText("dialog")).assertIsDisplayed()
        assertMessageOnlyIn("detail")
    }

    @Test
    fun remainingPaneShowsTheMessageAfterTheTopPaneCloses() = runComposeUiTest {
        showMessageOver(SnackDetail)

        runOnIdle { backStack.removeLastOrNull() }
        waitForIdle()

        assertMessageOnlyIn("list")
    }

    @Test
    fun messageStaysInTheTopPaneWhileItIsClosing() = runComposeUiTest {
        showMessageOver(SnackDetail)

        mainClock.autoAdvance = false
        backStack.removeLastOrNull()
        mainClock.advanceTimeBy(FADE_MILLIS / 2L)

        onNodeWithTag("list").assertIsDisplayed()
        assertMessageOnlyIn("detail")
    }

    @Test
    fun resizingKeepsTheMessageInTheTopPane() = runComposeUiTest {
        showMessageOver(SnackDetail)

        runOnIdle { twoPanes.value = false }
        waitForIdle()
        assertMessageOnlyIn("detail")

        runOnIdle { twoPanes.value = true }
        waitForIdle()
        onNodeWithTag("list").assertIsDisplayed()
        assertMessageOnlyIn("detail")
    }

    @Test
    fun singlePaneShowsTheMessage() = runComposeUiTest {
        twoPanes.value = false
        showMessageOver()

        assertMessageOnlyIn("list")
    }
}
