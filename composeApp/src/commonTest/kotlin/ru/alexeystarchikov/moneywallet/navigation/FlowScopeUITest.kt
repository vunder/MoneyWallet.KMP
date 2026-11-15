package ru.alexeystarchikov.moneywallet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Routes must not be private: Nav2 looks up their serializers via reflection on JVM
@Serializable
internal data object Root

@Serializable
internal data object Parent

@Serializable
internal data object OtherParent

@Serializable
internal data object Child

@Serializable
internal data class ParentWithArgument(val id: String, val flag: Boolean = false)

private class ProbeViewModel : ViewModel() {
    var cleared = false

    override fun onCleared() {
        cleared = true
    }
}

@OptIn(ExperimentalTestApi::class)
class FlowScopeUITest {
    private val viewModels = mutableMapOf<String, ProbeViewModel?>()

    private val hostOwner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    @Composable
    private fun Probe(name: String, owner: ViewModelStoreOwner? = LocalViewModelStoreOwner.current) {
        viewModels[name] = owner?.let { viewModel(viewModelStoreOwner = it) { ProbeViewModel() } }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.setNavHost(
        start: Any = Root,
        graph: NavGraphBuilder.() -> Unit
    ): NavHostController {
        lateinit var navController: NavHostController
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides hostOwner) {
                navController = rememberNavController()
                CompositionLocalProvider(LocalFlowScope provides NavControllerFlowScope(navController)) {
                    NavHost(navController = navController, startDestination = start, builder = graph)
                }
            }
        }
        waitForIdle()
        return navController
    }

    @Test
    fun childSharesParentViewModel() = runComposeUiTest {
        val navController = setNavHost {
            composable<Root> {}
            composable<Parent> { Probe("parent") }
            composable<Child> {
                Probe("child-own")
                Probe("child-shared", flowScopeOwner<Parent>())
            }
        }

        runOnIdle { navController.navigate(Parent) }
        runOnIdle { navController.navigate(Child) }
        waitForIdle()

        assertNotNull(viewModels["parent"])
        assertSame(viewModels["parent"], viewModels["child-shared"])
        assertNotSame(viewModels["parent"], viewModels["child-own"])
    }

    @Test
    fun nearestOfSeveralParentTypesIsUsed() = runComposeUiTest {
        val navController = setNavHost {
            composable<Root> {}
            composable<OtherParent> { Probe("other") }
            composable<Parent> { Probe("parent") }
            composable<Child> { Probe("child-shared", flowScopeOwner(Parent::class, OtherParent::class)) }
        }

        runOnIdle { navController.navigate(OtherParent) }
        runOnIdle { navController.navigate(Parent) }
        runOnIdle { navController.navigate(Child) }
        waitForIdle()

        assertSame(viewModels["parent"], viewModels["child-shared"])
        assertNotSame(viewModels["other"], viewModels["child-shared"])
    }

    @Test
    fun missingParentGivesNoOwner() = runComposeUiTest {
        setNavHost(start = Child) {
            composable<Parent> {}
            composable<Child> { Probe("child-shared", flowScopeOwnerOrNull<Parent>()) }
        }

        assertTrue(viewModels.containsKey("child-shared"))
        assertNull(viewModels["child-shared"])
    }

    @Test
    fun childReadsParentRoute() = runComposeUiTest {
        var parentRoute: ParentWithArgument? = null
        val navController = setNavHost {
            composable<Root> {}
            composable<ParentWithArgument> {}
            composable<Child> { parentRoute = flowScopeRoute<ParentWithArgument>() }
        }

        runOnIdle { navController.navigate(ParentWithArgument(id = "42", flag = true)) }
        runOnIdle { navController.navigate(Child) }
        waitForIdle()

        assertEquals(ParentWithArgument(id = "42", flag = true), parentRoute)
    }

    @Test
    fun sharedViewModelIsClearedWhenParentLeavesTheStack() = runComposeUiTest {
        val navController = setNavHost {
            composable<Root> {}
            composable<Parent> { Probe("parent") }
            composable<Child> { Probe("child-shared", flowScopeOwner<Parent>()) }
        }

        runOnIdle { navController.navigate(Parent) }
        runOnIdle { navController.navigate(Child) }
        waitForIdle()
        val shared = assertNotNull(viewModels["child-shared"])

        runOnIdle { navController.popBackStack() }
        waitForIdle()
        assertFalse(shared.cleared, "parent is still on the stack")

        runOnIdle { navController.popBackStack() }
        waitForIdle()
        assertTrue(shared.cleared, "parent was popped")
    }
}
