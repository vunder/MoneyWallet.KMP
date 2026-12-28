package ru.alexeystarchikov.moneywallet.reports

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import moneywallet.reports.generated.resources.Res
import moneywallet.reports.generated.resources.title_activity_reports
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.KoinIsolatedContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.dao.ReceiverDao
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.navigation.BackStackNavigator
import ru.alexeystarchikov.moneywallet.navigation.FlowScope
import ru.alexeystarchikov.moneywallet.navigation.LocalFlowScope
import ru.alexeystarchikov.moneywallet.navigation.LocalResultEventBus
import ru.alexeystarchikov.moneywallet.navigation.ResultEventBus
import ru.alexeystarchikov.moneywallet.navigation.rememberAppListDetailSceneStrategy
import ru.alexeystarchikov.moneywallet.rememberSnackbarPaneNavEntryDecorator
import ru.alexeystarchikov.moneywallet.reports.application.ReportDetailsViewModel
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.reports.application.ReportsViewModel
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportRoutes
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val MESSAGE = "message"
private const val ACTION = "action"

/** All entries of the test share one ViewModel owner, so no parent has to be resolved */
private object NoParents : FlowScope {
    @Composable
    override fun ownerOrNull(parents: List<KClass<*>>): ViewModelStoreOwner? = null

    @Composable
    override fun <T : Any> routeOrNull(parent: KClass<T>): T? = null
}

@OptIn(ExperimentalTestApi::class)
class ReportsSnackbarUITest {
    private val report = ReportRoutes.ReportScreen("Receivers", "", "")
    private val settings = ReportRoutes.ReportSettingsScreen("Receivers", "")
    private val transactions = ReportRoutes.ReportTransactionsScreen("Receivers", "", "")

    private val viewModelOwner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }
    private var listTitle = ""
    private var result: SnackbarResult? = null

    private fun database(): IMoneyWalletDatabase {
        val accounts = mock<AccountDao> { every { all } returns flowOf(emptyList()) }
        val categories = mock<CategoryDao> { every { getStructured() } returns flowOf(emptyList()) }
        val projects = mock<ProjectDao> { every { getStructured() } returns flowOf(emptyList()) }
        val receivers = mock<ReceiverDao> { every { getStructured() } returns flowOf(emptyList()) }
        val currencies = mock<CurrencyDao> { every { observeAll() } returns flowOf(emptyList()) }
        val tags = mock<TagDao> { every { allFlow() } returns flowOf(emptyList()) }
        return mock {
            every { accountRepo } returns AccountRepository(accounts)
            every { categoryDao } returns categories
            every { projectDao } returns projects
            every { receiverDao } returns receivers
            every { currencyRepo } returns CurrencyRepositoryImpl(currencies)
            every { tagDao } returns tags
        }
    }

    // No report type in the saved state, so no report is calculated
    private val koin = koinApplication {
        modules(module {
            viewModel {
                val enumerator = mock<ReportEnumerator> {
                    every { customReports } returns flowOf(emptyList())
                    every { standardReports } returns flowOf(emptyList())
                }
                ReportsViewModel(enumerator, mock())
            }
            viewModel {
                ReportDetailsViewModel(SavedStateHandle(), mock(), mock(), mock(), mock(), mock(), mock())
            }
            viewModel {
                val preferences = mock<TransactionPreferenceAccessor> {
                    every { preserveDecimalsFlow } returns flowOf(false)
                }
                ReportSettingsViewModel(database(), preferences, mock(MockMode.autofill))
            }
        })
    }

    /** Shows [MESSAGE] while [keys] are opened on top of the report list */
    private fun ComposeUiTest.showMessageOver(vararg keys: NavKey, twoPanes: Boolean = false) {
        val backStack = mutableStateListOf<NavKey>(ReportRoutes.ReportsListScreen, *keys)
        setContent {
            listTitle = stringResource(Res.string.title_activity_reports)
            val hostState = remember { SnackbarHostState() }
            LaunchedEffect(Unit) {
                result = hostState.showSnackbar(MESSAGE, ACTION, duration = SnackbarDuration.Indefinite)
            }
            KoinIsolatedContext(koin) {
                CompositionLocalProvider(
                    LocalSnackbarHostState provides hostState,
                    LocalViewModelStoreOwner provides viewModelOwner,
                    LocalFlowScope provides NoParents,
                    LocalResultEventBus provides remember { ResultEventBus() }
                ) {
                    NavDisplay(
                        backStack = backStack,
                        onBack = { backStack.removeLastOrNull() },
                        entryDecorators = listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberSnackbarPaneNavEntryDecorator(backStack)
                        ),
                        sceneStrategies = listOf(rememberAppListDetailSceneStrategy(twoPanes)),
                        entryProvider = remember {
                            entryProvider {
                                reportsNavigation(BackStackNavigator(backStack), onOpenTransaction = {})
                            }
                        }
                    )
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.assertMessageShownOnce() {
        onAllNodesWithText(MESSAGE).assertCountEquals(1)
        onNodeWithText(MESSAGE).assertIsDisplayed()
    }

    // A snackbar is centered in its pane, so in a single pane the space on both sides is about equal
    private fun ComposeUiTest.assertMessageOnlyInTheRightPane() {
        assertMessageShownOnce()
        val spaceLeft = onNodeWithText(MESSAGE).getUnclippedBoundsInRoot().left
        val spaceRight =
            onRoot().getUnclippedBoundsInRoot().right - onNodeWithText(ACTION).getUnclippedBoundsInRoot().right
        assertTrue(spaceLeft > spaceRight * 2, "left: $spaceLeft, right: $spaceRight")
    }

    @Test
    fun reportListShowsTheMessage() = runComposeUiTest {
        showMessageOver()
        assertMessageShownOnce()
    }

    @Test
    fun reportShowsTheMessage() = runComposeUiTest {
        showMessageOver(report)
        assertMessageShownOnce()
    }

    @Test
    fun reportTransactionsShowTheMessage() = runComposeUiTest {
        showMessageOver(report, transactions)
        assertMessageShownOnce()
    }

    @Test
    fun reportSettingsShowTheMessage() = runComposeUiTest {
        showMessageOver(report, settings)
        assertMessageShownOnce()
    }

    @Test
    fun messageActionWorks() = runComposeUiTest {
        showMessageOver(report)

        onNodeWithText(ACTION).performClick()
        waitForIdle()

        assertEquals(SnackbarResult.ActionPerformed, result)
        onAllNodesWithText(MESSAGE).assertCountEquals(0)
    }

    @Test
    fun messageIsOnlyInTheReportNextToTheList() = runComposeUiTest {
        showMessageOver(report, twoPanes = true)
        onNodeWithText(listTitle).assertIsDisplayed()
        assertMessageOnlyInTheRightPane()
    }

    @Test
    fun messageIsOnlyInTheSettingsNextToTheReport() = runComposeUiTest {
        showMessageOver(report, settings, twoPanes = true)
        assertMessageOnlyInTheRightPane()
    }

    @Test
    fun messageIsOnlyInTheTransactionsNextToTheReport() = runComposeUiTest {
        showMessageOver(report, transactions, twoPanes = true)
        assertMessageOnlyInTheRightPane()
    }
}
