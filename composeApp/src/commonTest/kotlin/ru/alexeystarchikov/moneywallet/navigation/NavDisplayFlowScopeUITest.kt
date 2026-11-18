package ru.alexeystarchikov.moneywallet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Keys are @Serializable: like Nav2, the decorator puts a key's fields into its SavedStateHandle
@Serializable
internal data object N3Root : NavKey

@Serializable
internal data object N3Parent : NavKey

@Serializable
internal data object N3OtherParent : NavKey

@Serializable
internal data object N3Child : NavKey

@Serializable
internal data class N3ParentWithArgument(val id: String) : NavKey

@Serializable
internal data class N3WithDefaults(val id: String, val config: String = "", val count: Int = 3) : NavKey

private class N3ArgsViewModel(val handle: SavedStateHandle) : ViewModel()

private val n3Keys = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(N3Root::class, N3Root.serializer())
        subclass(N3Parent::class, N3Parent.serializer())
        subclass(N3OtherParent::class, N3OtherParent.serializer())
        subclass(N3Child::class, N3Child.serializer())
        subclass(N3ParentWithArgument::class, N3ParentWithArgument.serializer())
        subclass(N3WithDefaults::class, N3WithDefaults.serializer())
    }
}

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
                        rememberFlowScopeNavEntryDecorator(backStack, n3Keys)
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
    fun keyArgumentsAreInTheSavedStateHandle() = runComposeUiTest {
        var own: N3ArgsViewModel? = null
        var fromChild: N3ArgsViewModel? = null
        setNavDisplay {
            entry<N3Root> {}
            entry<N3ParentWithArgument> {
                own = viewModel { N3ArgsViewModel(createSavedStateHandle()) }
            }
            entry<N3Child> {
                fromChild = viewModel(viewModelStoreOwner = flowScopeOwner<N3ParentWithArgument>()) {
                    N3ArgsViewModel(createSavedStateHandle())
                }
            }
        }

        push(N3ParentWithArgument("42"), N3Child)

        assertEquals("42", own?.handle?.get<String>("id"))
        assertSame(own, fromChild)
    }

    // Like Navigation 2, arguments left at their default value are in the SavedStateHandle too
    @Test
    fun defaultKeyArgumentsAreInTheSavedStateHandle() = runComposeUiTest {
        var viewModel: N3ArgsViewModel? = null
        setNavDisplay {
            entry<N3Root> {}
            entry<N3WithDefaults> {
                viewModel = viewModel { N3ArgsViewModel(createSavedStateHandle()) }
            }
        }

        push(N3WithDefaults("42"))

        assertEquals("42", viewModel?.handle?.get<String>("id"))
        assertEquals("", viewModel?.handle?.get<String>("config"))
        assertEquals(3, viewModel?.handle?.get<Int>("count"))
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
