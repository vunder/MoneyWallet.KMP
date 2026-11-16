package ru.alexeystarchikov.moneywallet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

internal data object N3Root : NavKey
internal data object N3Parent : NavKey
internal data object N3OtherParent : NavKey
internal data object N3Child : NavKey
internal data class N3ParentWithArgument(val id: String) : NavKey

private class N3ProbeViewModel : ViewModel() {
    var cleared = false

    override fun onCleared() {
        cleared = true
    }
}

@OptIn(ExperimentalTestApi::class)
class NavDisplayFlowScopeUITest {
    private val viewModels = mutableMapOf<String, N3ProbeViewModel?>()
    private val backStack = mutableStateListOf<NavKey>(N3Root)

    private val hostOwner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    @Composable
    private fun Probe(name: String, owner: ViewModelStoreOwner? = LocalViewModelStoreOwner.current) {
        viewModels[name] = owner?.let { viewModel(viewModelStoreOwner = it) { N3ProbeViewModel() } }
    }

    private fun ComposeUiTest.setNavDisplay(entries: EntryProviderScope<NavKey>.() -> Unit) {
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides hostOwner) {
                NavDisplay(
                    backStack = backStack,
                    onBack = { backStack.removeLastOrNull() },
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberFlowScopeNavEntryDecorator(backStack)
                    ),
                    entryProvider = remember { entryProvider(builder = entries) }
                )
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.push(vararg keys: NavKey) {
        keys.forEach {
            runOnIdle { backStack.add(it) }
            waitForIdle()
        }
    }

    @Test
    fun childSharesParentViewModel() = runComposeUiTest {
        setNavDisplay {
            entry<N3Root> {}
            entry<N3Parent> { Probe("parent") }
            entry<N3Child> {
                Probe("child-own")
                Probe("child-shared", flowScopeOwner<N3Parent>())
            }
        }

        push(N3Parent, N3Child)

        assertNotNull(viewModels["parent"])
        assertSame(viewModels["parent"], viewModels["child-shared"])
        assertNotSame(viewModels["parent"], viewModels["child-own"])
    }

    @Test
    fun nearestOfSeveralParentTypesIsUsed() = runComposeUiTest {
        setNavDisplay {
            entry<N3Root> {}
            entry<N3OtherParent> { Probe("other") }
            entry<N3Parent> { Probe("parent") }
            entry<N3Child> { Probe("child-shared", flowScopeOwner(N3Parent::class, N3OtherParent::class)) }
        }

        push(N3OtherParent, N3Parent, N3Child)

        assertSame(viewModels["parent"], viewModels["child-shared"])
        assertNotSame(viewModels["other"], viewModels["child-shared"])
    }

    @Test
    fun missingParentGivesNoOwner() = runComposeUiTest {
        setNavDisplay {
            entry<N3Root> {}
            entry<N3Child> { Probe("child-shared", flowScopeOwnerOrNull<N3Parent>()) }
        }

        push(N3Child)

        assertTrue(viewModels.containsKey("child-shared"))
        assertNull(viewModels["child-shared"])
    }

    @Test
    fun childReadsParentRoute() = runComposeUiTest {
        var parentRoute: N3ParentWithArgument? = null
        setNavDisplay {
            entry<N3Root> {}
            entry<N3ParentWithArgument> {}
            entry<N3Child> { parentRoute = flowScopeRoute<N3ParentWithArgument>() }
        }

        push(N3ParentWithArgument("42"), N3Child)

        assertEquals(N3ParentWithArgument("42"), parentRoute)
    }

    @Test
    fun sharedViewModelIsClearedWhenParentLeavesTheStack() = runComposeUiTest {
        setNavDisplay {
            entry<N3Root> {}
            entry<N3Parent> { Probe("parent") }
            entry<N3Child> { Probe("child-shared", flowScopeOwner<N3Parent>()) }
        }

        push(N3Parent, N3Child)
        val shared = assertNotNull(viewModels["child-shared"])

        runOnIdle { backStack.removeLastOrNull() }
        waitForIdle()
        assertFalse(shared.cleared, "parent is still on the stack")

        runOnIdle { backStack.removeLastOrNull() }
        waitForIdle()
        assertTrue(shared.cleared, "parent was popped")
    }
}
