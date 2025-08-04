package ru.alexeystarchikov.moneywallet.transaction_edit

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.savedstate.read
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_no
import moneywallet.composeapp.generated.resources.transaction_editor_cancel_changes
import moneywallet.composeapp.generated.resources.transaction_editor_confirm_cancel
import moneywallet.composeapp.generated.resources.transaction_editor_has_changed
import net.thauvin.erik.urlencoder.UrlEncoderUtil
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.application.ScanQrCodeViewModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.convertToString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUuidOrNull
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.parseReceipt
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.helpers.zero
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.map.presentation.LocationSelectionDialog
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsScreen
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.CategoryAndAccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditCategoryDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditProjectDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditReceiverDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ProjectSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReceiverSelectDialogContent
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.transaction_edit.application.CurrencyTransferViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.CurrentLocationViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ScheduledTransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.SplitEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.CurrencyTransferUiState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.LocationData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitSumAmount
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.CurrencyTransferDialogContent
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.RefreshCurrencyRateState
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.SplitEditDialogContent
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.TransactionEditBackHandler
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.TransactionEditScreen
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.TransactionImagesScreen
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import kotlin.uuid.Uuid

@Composable
private fun <T> NavBackStackEntry.PassViaState(name: String, setter: (T) -> Unit) {
    var seed by remember { mutableIntStateOf(0) }
    LaunchedEffect(seed) {
        savedStateHandle.getStateFlow<T?>(name, null)
            .filterNotNull()
            .collect {
                setter(it)
                savedStateHandle.remove<T?>(name)
                ++seed
            }
    }
}

fun NavGraphBuilder.transactionEditNavigation(
    navController: NavHostController
) {
    composable(
        route = TransactionEditScreen.EditorScreen.routeTemplate,
        deepLinks = listOf(navDeepLink {
            uriPattern = "mwapp://${TransactionEditScreen.EditorScreen.routeTemplate}"
        }),
        arguments = listOf(
            navArgument("transaction") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("duplicate") {
                type = NavType.BoolType
                defaultValue = false
            },
            navArgument("account") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            },
            navArgument("qr") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            },
            navArgument("schedule") {
                type = NavType.BoolType
                defaultValue = false
            },
            navArgument("scheduleRegular") {
                type = NavType.BoolType
                defaultValue = false
            },
            navArgument("editAndExecute") {
                type = NavType.BoolType
                defaultValue = false
            },
            navArgument("receiver") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            },
            navArgument("category") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            },
            navArgument("project") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            },
            navArgument("amount") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("shortcutId") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            },
        )
    ) { backStackEntry ->
        val transactionId =
            backStackEntry.arguments?.read { getUuidOrNull("transaction") } ?: emptyGuid()
        val schedule = backStackEntry.arguments?.read { getBooleanOrNull("schedule") } == true
        val scheduleRegular =
            backStackEntry.arguments?.read { getBooleanOrNull("scheduleRegular") } == true
        val editAndExecute =
            backStackEntry.arguments?.read { getBooleanOrNull("editAndExecute") } == true

        val transactionEditViewModel = if (schedule)
            koinViewModel<ScheduledTransactionEditViewModel>(viewModelStoreOwner = backStackEntry).apply {
                if (scheduleRegular)
                    scheduleRegularTransaction(transactionId)
            }
        else
            koinViewModel<TransactionEditViewModel>(viewModelStoreOwner = backStackEntry).apply {
                if (editAndExecute)
                    editAndExecuteSchedule(transactionId)
            }
        val rootEntry = remember(backStackEntry) { navController.getBackStackEntry("main") }
        val scanViewModel = koinViewModel<ScanQrCodeViewModel>(viewModelStoreOwner = rootEntry)

        if (!scheduleRegular && !editAndExecute)
            transactionEditViewModel.setId(transactionId)

        if (!backStackEntry.savedStateHandle.contains("foo")) {
            backStackEntry.arguments?.read {
                if (contains("shortcutId")) {
                    getStringOrNull("atDate")?.let {
                        transactionEditViewModel.setDate(LocalDate.parse(UrlEncoderUtil.decode(it)))
                        transactionEditViewModel.discardChanges()
                    }
                    getStringOrNull("receiver")?.let {
                        transactionEditViewModel.setReceiverId(it.toUUID())
                        transactionEditViewModel.discardChanges()
                    }
                    getStringOrNull("category")?.let {
                        transactionEditViewModel.setCategoryId(it.toUUID())
                        transactionEditViewModel.discardChanges()
                    }
                    getStringOrNull("project")?.let {
                        transactionEditViewModel.projectId = it.toUUID()
                        transactionEditViewModel.discardChanges()
                    }
                    getStringOrNull("memo")?.let {
                        transactionEditViewModel.setMemo(UrlEncoderUtil.decode(it))
                        transactionEditViewModel.discardChanges()
                    }
                    getStringOrNull("contact")?.let {
                        transactionEditViewModel.setContact(UrlEncoderUtil.decode(it))
                        transactionEditViewModel.discardChanges()
                    }
                    getStringOrNull("amount")?.let {
                        transactionEditViewModel.amount = it.convertToBigDecimal()
                        transactionEditViewModel.discardChanges()
                    }
                    getStringOrNull("tags")?.let {
                        val tags = UrlEncoderUtil.decode(it).split('|')
                        tags.forEach { t -> transactionEditViewModel.addTag(t) }
                        transactionEditViewModel.discardChanges()
                    }
                }
                getStringOrNull("qr")?.let {
                    if (it.isNotBlank()) {
                        Log.d("", "Receipt info within TransactionNavigation $it")
                        CoroutineScope(Dispatchers.IO).launch {
                            transactionEditViewModel.handleReceiptInfo(it.parseReceipt())
                        }
                    }
                }
            }
            backStackEntry.savedStateHandle["foo"] = true
        }

        backStackEntry.PassViaState<String>("amount") {
            transactionEditViewModel.amount = it.convertToBigDecimal()
        }
        backStackEntry.PassViaState<String>("account") { transactionEditViewModel.setAccountId(it.toUUID()) }
        backStackEntry.PassViaState<String>("category") { transactionEditViewModel.setCategoryId(it.toUUID()) }
        backStackEntry.PassViaState<String>("other-account") {
            transactionEditViewModel.otherAccountId = it.toUUID()
        }
        backStackEntry.PassViaState<String>("project") {
            transactionEditViewModel.projectId = it.toUUID()
        }
        backStackEntry.PassViaState<String>("receiver") { transactionEditViewModel.setReceiverId(it.toUUID()) }
        backStackEntry.PassViaState<DoubleArray>("location") {
            transactionEditViewModel.setManualLocation(it[0], it[1])
        }

        val sourceAccount = transactionEditViewModel.sourceAccount.collectAsState(initial = null)
        val hasChanges = transactionEditViewModel.hasChanges.collectAsState()

        var showUnsavedChangedDialog by remember { mutableStateOf(false) }
        TransactionEditBackHandler(state = hasChanges) {
            showUnsavedChangedDialog = true
        }

        val coroutineScope = rememberCoroutineScope()

        Scaffold { ip ->
            TransactionEditScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(ip)
                    .consumeWindowInsets(ip)
                    .safeContentPadding() // for iOS
                ,
                viewModel = transactionEditViewModel,
                scanViewModel = scanViewModel,
                onAmountChangeRequest = {
                    navController.navigate(
                        TransactionEditScreen.AmountScreen.edit(
                            amount = transactionEditViewModel.amount,
                            currencyDigits = transactionEditViewModel.currencyDigits,
                            isNegative = transactionEditViewModel.isNegative
                        )
                    )
                },
                onTransactionCategoryChangeRequest = {
                    coroutineScope.launch {
                        navController.navigate(
                            TransactionEditScreen.CategoryTransactionSelectScreen.select(
                                transactionEditViewModel.preferredCategoryId.first(),
                                transactionEditViewModel.preferredAccountId.first()
                            )
                        )
                    }
                },
                onReceiverChangeRequest = {
                    navController.navigate(
                        TransactionEditScreen.ReceiverSelectScreen.select(
                            transactionEditViewModel.canChangeLocation.value && !transactionEditViewModel.editMode.value,
                            transactionEditViewModel.receiverId
                        )
                    )
                },
                onAccountSelectRequest = {
                    navController.navigate(
                        TransactionEditScreen.AccountSelectScreen.select(
                            transactionEditViewModel.accountId
                        )
                    )
                },
                onProjectSelectRequest = {
                    coroutineScope.launch {
                        navController.navigate(
                            TransactionEditScreen.ProjectSelectScreen.select(
                                transactionEditViewModel.preferredProjectId.first()
                            )
                        )
                    }
                },
                onAddSplit = {
                    val amount = when (val splitsSum = transactionEditViewModel.splitsSum.value) {
                        is SplitSumAmount.Exceed -> splitsSum.extraValue
                        is SplitSumAmount.NotAssigned -> splitsSum.extraValue
                        else -> null
                    }
                    navController.navigate(
                        TransactionEditScreen.SplitEditScreen.new(
                            sourceAccount.value?.second?.id,
                            amount
                        )
                    )
                },
                onEditSplit = {
                    navController.navigate(
                        TransactionEditScreen.SplitEditScreen.edit(
                            it,
                            sourceAccount.value?.second?.id
                        )
                    )
                },
                onDuplicateSplit = {
                    navController.navigate(
                        TransactionEditScreen.SplitEditScreen.duplicate(
                            it,
                            sourceAccount.value?.second?.id
                        )
                    )
                },
                onCurrencyTransfer = {
                    val otherAmount = transactionEditViewModel.otherAmount
                    navController.navigate(
                        TransactionEditScreen.CurrencyTransfer.transfer(
                            sourceAccountId = transactionEditViewModel.accountId,
                            destAccountId = transactionEditViewModel.otherAccountId ?: emptyGuid(),
                            amount = transactionEditViewModel.amount,
                            result = if (otherAmount.isZero()) null else otherAmount
                        )
                    )
                },
                onTransactionImages = { navController.navigate(TransactionEditScreen.TransactionImagesScreen.route) },
                onNavigateToFnsLogin = {
                    navController.navigate(PrefsScreen.TransactionsScreen.route + "?scrollTo=fns_login_key")
                },
                onChangeLocation = {
                    when (it) {
                        is LocationData.Value ->
                            navController.navigate(
                                TransactionEditScreen.TransactionLocation.select(
                                    it.lat,
                                    it.lon,
                                    // It is temporary only when creating a new transaction
                                    !transactionEditViewModel.editMode.value
                                )
                            )

                        is LocationData.ManualValue ->
                            navController.navigate(
                                TransactionEditScreen.TransactionLocation.select(
                                    it.lat,
                                    it.lon,
                                    false
                                )
                            )

                        else ->
                            navController.navigate(TransactionEditScreen.TransactionLocation.select())
                    }

                },
                onGoBack = { hadChanges, force ->
                    Log.d("", "BACK!!!! with force=$force hadChanges=$hadChanges")
                    if (force && hadChanges != null)
                        navController.previousBackStackEntry?.savedStateHandle?.set(
                            "changed",
                            hadChanges
                        )
                    else
                        navController.previousBackStackEntry?.savedStateHandle?.remove<Boolean>("changed")

                    if (force || hadChanges != true)
                    // Force "back" to skip transaction changes back handler
                        navController.navigateUp()
                    else {
                        showUnsavedChangedDialog = true
                    }
                }
            )

            if (showUnsavedChangedDialog) {
                AlertDialog(
                    onDismissRequest = { showUnsavedChangedDialog = false },
                    title = { Text(stringResource(Res.string.transaction_editor_has_changed)) },
                    text = { Text(stringResource(Res.string.transaction_editor_cancel_changes)) },
                    confirmButton = {
                        TextButton(onClick = {
                            showUnsavedChangedDialog = false
                            transactionEditViewModel.discardChanges()
                            navController.previousBackStackEntry?.savedStateHandle?.set(
                                "changed",
                                false
                            )
                            navController.navigateUp()
                        }) {
                            Text(stringResource(Res.string.transaction_editor_confirm_cancel))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showUnsavedChangedDialog = false }) {
                            Text(stringResource(Res.string.dialog_no))
                        }
                    }
                )
            }
        }
    }

    dialog(
        route = TransactionEditScreen.AccountSelectScreen.routeTemplate,
        arguments = listOf(navArgument("account") {
            type = NavType.StringType
        })
    ) { backStackEntry ->
        val accountListViewModel =
            koinViewModel<AccountListViewModel>(viewModelStoreOwner = backStackEntry)
        val accounts by accountListViewModel.accounts.collectAsState(initial = persistentListOf())
        val selectedId = backStackEntry.arguments?.read { getUuidOrNull("account") }

        AccountSelectDialogContent(
            accounts = accounts,
            onAccountSelected = {
                accountListViewModel.setAccountId(it.id)
                navController.previousBackStackEntry?.savedStateHandle?.set(
                    "account",
                    it.id.asString()
                )
                navController.navigateUp()
            },
            selectedAccount = selectedId
        )
    }

    dialog(
        route = TransactionEditScreen.CategoryTransactionSelectScreen.routeTemplate,
        arguments = listOf(
            navArgument("category") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("account") {
                type = NavType.StringType
                nullable = true
            }
        )
    ) { backStackEntry ->
        val categoriesViewModel =
            koinViewModel<CategorySelectViewModel>(viewModelStoreOwner = backStackEntry)
        val accountListViewModel =
            koinViewModel<AccountListViewModel>(viewModelStoreOwner = backStackEntry)
        val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())
        val topFrequentCategories by categoriesViewModel.topFrequentCategories.collectAsState(
            initial = persistentListOf()
        )
        val accounts by accountListViewModel.accounts.collectAsState(initial = persistentListOf())
        val selectedCategoryId = backStackEntry.arguments?.read { getUuidOrNull("category") }
        val selectedAccountId = backStackEntry.arguments?.read { getUuidOrNull("account") }

        val activateCategorySearch by categoriesViewModel.activateCategorySearch.collectAsState()
        val lastUsedCategoryId by categoriesViewModel.lastUsedCategoryId.collectAsState(null)
        val lastUsedTransferAccountId by categoriesViewModel.lastUsedTransferAccountId.collectAsState(
            null
        )

        CategoryAndAccountSelectDialogContent(
            topCategories = topFrequentCategories,
            categories = categories,
            onFilterChange = categoriesViewModel::setFilter,
            accounts = accounts,
            onCategorySelect = {
                categoriesViewModel.setLastUsedCategoryId(it.id)
                navController.previousBackStackEntry?.savedStateHandle?.set(
                    "category",
                    it.id.asString()
                )
                navController.navigateUp()
            },
            onAccountSelect = {
                categoriesViewModel.setLastUsedTransferAccountId(it.id)
                navController.previousBackStackEntry?.savedStateHandle?.set(
                    "other-account",
                    it.id.asString()
                )
                navController.navigateUp()
            },
            isSearchActive = activateCategorySearch,
            selectedCategory = selectedCategoryId ?: lastUsedCategoryId,
            selectedAccount = selectedAccountId ?: lastUsedTransferAccountId,
            onAddCategory = { navController.navigate(TransactionEditScreen.AddCategoryScreen.route) }
        )
    }

    dialog(route = TransactionEditScreen.AddCategoryScreen.route) { backStackEntry ->
        val categoriesViewModel = koinViewModel<CategorySelectViewModel>()
        val entry = remember(backStackEntry) {
            navController.getBackStackEntry(TransactionEditScreen.EditorScreen.routeTemplate)
        }
        val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())

        EditCategoryDialog(
            "", "", null, null,
            categories,
            onConfirm = { name, description, income, parent ->
                categoriesViewModel.add(name, description, income, parent) { category ->
                    entry.savedStateHandle["category"] = category.id.asString()
                    navController.popBackStack(
                        TransactionEditScreen.EditorScreen.routeTemplate,
                        false
                    )
                }
            },
            onDismiss = { navController.navigateUp() }
        )
    }

    dialog(
        route = TransactionEditScreen.ProjectSelectScreen.routeTemplate,
        arguments = listOf(navArgument("project") {
            type = NavType.StringType
            nullable = true
        })
    ) { backStackEntry ->
        val selectedProject = backStackEntry.arguments?.read { getUuidOrNull("project") }
        val projectsViewModel = koinViewModel<ProjectsViewModel>()
        val projects by projectsViewModel.projectsTree.collectAsState(initial = persistentListOf())
        val activateProjectSearch by projectsViewModel.activateProjectSearch.collectAsState()

        ProjectSelectDialogContent(
            projects = projects,
            scrollToItem = selectedProject,
            onQueryChange = projectsViewModel::setQuery,
            onSelected = {
                projectsViewModel.setLastUsedProjectId(it.id)
                navController.previousBackStackEntry?.savedStateHandle?.set(
                    "project",
                    it.id.asString()
                )
                navController.navigateUp()
            },
            isSearchActive = activateProjectSearch,
            onAddProject = { navController.navigate(TransactionEditScreen.AddProjectScreen.route) }
        )
    }

    dialog(route = TransactionEditScreen.AddProjectScreen.route) { backStackEntry ->
        val projectsViewModel = koinViewModel<ProjectsViewModel>()
        val entry = remember(backStackEntry) {
            navController.getBackStackEntry(TransactionEditScreen.EditorScreen.routeTemplate)
        }
        val projects by projectsViewModel.projectsTree.collectAsState(initial = persistentListOf())
        val extendedProjects = remember(projects) { (listOf(null) + projects).toImmutableList() }

        EditProjectDialog(
            "", "", null, extendedProjects,
            onConfirm = { name, description, parent ->
                projectsViewModel.add(name, description, parent) { project ->
                    entry.savedStateHandle["project"] = project.id.asString()
                    navController.popBackStack(
                        TransactionEditScreen.EditorScreen.routeTemplate,
                        false
                    )
                }
            },
            onDismiss = { navController.navigateUp() }
        )
    }

    dialog(
        route = TransactionEditScreen.ReceiverSelectScreen.routeTemplate,
        arguments = listOf(
            navArgument("useLocation") {
                type = NavType.BoolType
                defaultValue = false

            },
            navArgument("receiver") {
                type = NavType.StringType
                nullable = true
            }
        )
    ) { backStackEntry ->
        val useLocation =
            backStackEntry.arguments?.read { getBooleanOrNull("useLocation") } == true
        val selectedReceiver = backStackEntry.arguments?.read { getUuidOrNull("receiver") }

        val receiversViewModel = koinViewModel<ReceiversViewModel>()
        receiversViewModel.setUseLocation(useLocation)
        val uiState by receiversViewModel.uiState.collectAsState(initial = ReceiversViewModel.UiState.EMPTY)

        ReceiverSelectDialogContent(
            closestReceivers = uiState.closestReceivers,
            receivers = uiState.receivers,
            scrollToItem = selectedReceiver,
            onQueryChange = receiversViewModel::setQuery,
            onSelected = {
                navController.previousBackStackEntry?.savedStateHandle?.set(
                    "receiver",
                    it.id.asString()
                )
                navController.navigateUp()
            },
            isSearchActive = uiState.activateReceiverSearch,
            onAddReceiver = { navController.navigate(TransactionEditScreen.AddReceiverScreen.route) }
        )
    }

    dialog(route = TransactionEditScreen.AddReceiverScreen.route) { backStackEntry ->
        val receiversViewModel = koinViewModel<ReceiversViewModel>()
        val entry = remember(backStackEntry) {
            navController.getBackStackEntry(TransactionEditScreen.EditorScreen.routeTemplate)
        }

        EditReceiverDialog(
            "", "",
            onConfirm = { name, description ->
                receiversViewModel.add(name, description) { receiver ->
                    entry.savedStateHandle["receiver"] = receiver.id.asString()
                    navController.popBackStack(
                        TransactionEditScreen.EditorScreen.routeTemplate,
                        false
                    )
                }
            },
            onDismiss = { navController.navigateUp() }
        )
    }

    dialog(
        route = TransactionEditScreen.AmountScreen.routeTemplate,
        arguments = listOf(
            navArgument("amount") {
                type = NavType.StringType
            },
            navArgument("currencyDigits") {
                type = NavType.IntType
            },
            navArgument("isNegative") {
                type = NavType.BoolType
            },
        )
    ) { backStackEntry ->
        val amountViewModel = koinViewModel<AmountViewModel>()

        if (!backStackEntry.savedStateHandle.contains("foo")) {
            val amount =
                backStackEntry.arguments?.read { getStringOrNull("amount")?.convertToBigDecimal() }
                    ?: BigDecimal.zero()
            val currencyDigits =
                backStackEntry.arguments?.read { getIntOrNull("currencyDigits") } ?: 2
            val isNegative =
                backStackEntry.arguments?.read { getBooleanOrNull("isNegative") } != false

            amountViewModel.setup(
                amount = amount,
                precision = currencyDigits,
                isNegative = isNegative
            )

            backStackEntry.savedStateHandle["foo"] = true
        }

        AmountSelectDialogContent(
            viewModel = amountViewModel,
            onDismiss = { navController.navigateUp() },
            onAmountSelected = {
                navController.previousBackStackEntry?.savedStateHandle?.set(
                    "amount",
                    amountViewModel.getCurrentNumber().convertToString()
                )
                navController.navigateUp()
            }
        )
    }

    dialog(
        route = TransactionEditScreen.SplitEditScreen.route + "?e={edit}&sid={split}&cid={category}&pid={project}&cur={currency}&a={amount}&m={memo}",
        arguments = listOf(
            navArgument("edit") {
                type = NavType.BoolType
                defaultValue = false
            },
            navArgument("split") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            },
            navArgument("category") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            },
            navArgument("project") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            },
            navArgument("currency") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            },
            navArgument("amount") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            },
            navArgument("memo") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            }
        ),
        dialogProperties = DialogProperties(dismissOnClickOutside = false)
    ) { backStackEntry ->
        val edit = backStackEntry.arguments?.read { getBooleanOrNull("edit") } == true
        val splitId = backStackEntry.arguments?.read { getUuidOrNull("split") } ?: Uuid.new()
        val categoryId = backStackEntry.arguments?.read { getUuidOrNull("category") }
        val projectId = backStackEntry.arguments?.read { getUuidOrNull("project") }
        val currencyId = backStackEntry.arguments?.read { getUuidOrNull("currency") }
        val amount =
            backStackEntry.arguments?.read { getStringOrNull("amount")?.convertToBigDecimal() }
                ?: BigDecimal.zero()
        val memoValue = backStackEntry.arguments?.read { getStringOrNull("memo") } ?: ""

        val splitEditViewModel =
            koinViewModel<SplitEditViewModel>(viewModelStoreOwner = backStackEntry)
        if (!backStackEntry.savedStateHandle.contains("foo")) {
            splitEditViewModel.setCategoryId(categoryId)
            splitEditViewModel.setProjectId(projectId)
            splitEditViewModel.setCurrencyId(currencyId)
            splitEditViewModel.setAmount(amount)
            splitEditViewModel.setMemo(memoValue)
            backStackEntry.savedStateHandle["foo"] = true
        }

        backStackEntry.PassViaState<String>("amount") {
            splitEditViewModel.setAmount(it.convertToBigDecimal())
        }

        val entry = remember(backStackEntry) {
            navController.getBackStackEntry(TransactionEditScreen.EditorScreen.routeTemplate)
        }
        val schedule = entry.arguments?.read { getBooleanOrNull("schedule") } == true

        val transactionEditViewModel = if (schedule)
            koinViewModel<ScheduledTransactionEditViewModel>(viewModelStoreOwner = entry)
        else
            koinViewModel<TransactionEditViewModel>(viewModelStoreOwner = entry)

        val categoryName = splitEditViewModel.categoryName.collectAsState()
        val projectName = splitEditViewModel.projectName.collectAsState()
        val amountText = splitEditViewModel.amountText.collectAsState()
        val memo = splitEditViewModel.memo.collectAsState()

        val coroutineScope = rememberCoroutineScope()

        SplitEditDialogContent(
            isNew = !edit,
            categoryName = categoryName,
            onCategoryClick = {
                navController.navigate(
                    TransactionEditScreen.CategorySplitSelectScreen.route(
                        splitEditViewModel.getCategoryId()
                    )
                )
            },
            onCategoryClear = { splitEditViewModel.setCategoryId(null) },
            projectName = projectName,
            onProjectClick = {
                navController.navigate(
                    TransactionEditScreen.ProjectSplitSelectScreen.route(
                        splitEditViewModel.getProjectId()
                    )
                )
            },
            onProjectClear = { splitEditViewModel.setProjectId(null) },
            amount = amountText,
            onAmountClick = {
                coroutineScope.launch {
                    navController.navigate(
                        TransactionEditScreen.AmountSplitScreen.edit(
                            splitEditViewModel.amount.first(),
                            splitEditViewModel.currency.value?.digits ?: 2,
                            splitEditViewModel.isNegativeFlow.first()
                        )
                    )
                }
            },
            memo,
            onMemoChange = splitEditViewModel::setMemo,
            onDismiss = { navController.navigateUp() },
            onSave = {
                splitEditViewModel.checkAmount {
                    transactionEditViewModel.editSplit(
                        splitId = splitId,
                        categoryId = splitEditViewModel.getCategoryId(),
                        projectId = splitEditViewModel.getProjectId(),
                        amount = splitEditViewModel.amount.first(),
                        memo = splitEditViewModel.memo.value
                    )
                    coroutineScope.launch {
                        navController.navigateUp()
                    }
                }
            }
        )
    }

    dialog(
        route = TransactionEditScreen.CategorySplitSelectScreen.route + "?category={category}",
        arguments = listOf(navArgument("category") {
            type = NavType.StringType
            defaultValue = null
            nullable = true
        })
    ) { backStackEntry ->
        val categoryId = backStackEntry.arguments?.read { getUuidOrNull("category") }

        val splitEditViewModel =
            koinViewModel<SplitEditViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)

        val categoriesViewModel = koinViewModel<CategorySelectViewModel>()
        val topFrequentCategories by categoriesViewModel.topFrequentCategories.collectAsState(
            initial = persistentListOf()
        )
        val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())
        val lastUsedCategoryId by categoriesViewModel.lastUsedCategoryId.collectAsState(null)
        val activateCategorySearch by categoriesViewModel.activateCategorySearch.collectAsState()

        CategoryAndAccountSelectDialogContent(
            topCategories = topFrequentCategories,
            categories = categories,
            onFilterChange = categoriesViewModel::setFilter,
            onCategorySelect = {
                categoriesViewModel.setLastUsedCategoryId(it.id)
                splitEditViewModel.setCategoryId(
                    it.id,
                    it is CategoryUiModel.IncomeCategoryUiModel
                ) {
                    navController.navigateUp()
                }
            },
            isSearchActive = activateCategorySearch,
            selectedCategory = categoryId ?: lastUsedCategoryId,
        )
    }

    dialog(
        route = TransactionEditScreen.ProjectSplitSelectScreen.route + "?project={project}",
        arguments = listOf(navArgument("project") {
            type = NavType.StringType
            defaultValue = null
            nullable = true
        })
    ) { backStackEntry ->
        val projectId = backStackEntry.arguments?.read { getUuidOrNull("project") }

        val splitEditViewModel =
            koinViewModel<SplitEditViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)

        val projectsViewModel = koinViewModel<ProjectsViewModel>()
        val projects by projectsViewModel.projectsTree.collectAsState(initial = persistentListOf())
        val lastUsedProjectId by projectsViewModel.lastUsedProjectId.collectAsState(null)
        val activateProjectSearch by projectsViewModel.activateProjectSearch.collectAsState()

        ProjectSelectDialogContent(
            projects = projects,
            scrollToItem = projectId ?: lastUsedProjectId,
            onQueryChange = projectsViewModel::setQuery,
            onSelected = {
                projectsViewModel.setLastUsedProjectId(it.id)
                splitEditViewModel.setProjectId(it.id)
                navController.navigateUp()
            },
            isSearchActive = activateProjectSearch
        )
    }

    dialog(
        route = TransactionEditScreen.AmountSplitScreen.routeTemplate,
        arguments = listOf(
            navArgument("amount") {
                type = NavType.StringType
            },
            navArgument("currencyDigits") {
                type = NavType.IntType
            },
            navArgument("isNegative") {
                type = NavType.BoolType
            },
        )
    ) { backStackEntry ->
        val amountViewModel = koinViewModel<AmountViewModel>()

        if (!backStackEntry.savedStateHandle.contains("foo")) {
            val amount =
                backStackEntry.arguments?.read { getStringOrNull("amount")?.convertToBigDecimal() }
                    ?: BigDecimal.zero()
            val currencyDigits =
                backStackEntry.arguments?.read { getIntOrNull("currencyDigits") } ?: 2
            val isNegative =
                backStackEntry.arguments?.read { getBooleanOrNull("isNegative") } != false

            amountViewModel.setup(
                amount = amount,
                precision = currencyDigits,
                isNegative = isNegative
            )

            backStackEntry.savedStateHandle["foo"] = true
        }

        AmountSelectDialogContent(
            viewModel = amountViewModel,
            onDismiss = { navController.navigateUp() },
            onAmountSelected = {
                navController.previousBackStackEntry?.savedStateHandle?.set(
                    "amount",
                    amountViewModel.getCurrentNumber().convertToString()
                )
                navController.navigateUp()
            }
        )
    }

    dialog(
        route = TransactionEditScreen.CurrencyTransfer.route + "/{source}/{amount}/{dest}?result={result}",
        arguments = listOf(
            navArgument("source") {
                type = NavType.StringType
            },
            navArgument("dest") {
                type = NavType.StringType
            },
            navArgument("amount") {
                type = NavType.StringType
            },
            navArgument("result") {
                type = NavType.StringType
                nullable = true
            }
        ),
        dialogProperties = DialogProperties(dismissOnClickOutside = false)
    ) { backStackEntry ->
        val sourceId = backStackEntry.arguments?.read { getUuidOrNull("source") }
        val destId = backStackEntry.arguments?.read { getUuidOrNull("dest") }
        val amount =
            backStackEntry.arguments?.read { getStringOrNull("amount")?.convertToBigDecimal() }
        val result =
            backStackEntry.arguments?.read { getStringOrNull("result")?.convertToBigDecimal() }

        if (sourceId == null || destId == null || amount == null) {
            val snackbarHostState = LocalSnackbarHostState.current
            LaunchedEffect(Unit) {
                snackbarHostState.showSnackbar("Cannot process with wrong transfer arguments")
                CrashesHelper.logError(
                    Throwable("wrong transfer"),
                    "currency-transfer-navigation",
                    mutableMapOf(
                        "sourceId" to (backStackEntry.arguments?.read { getStringOrNull("source") }
                            ?: ""),
                        "destId" to (backStackEntry.arguments?.read { getStringOrNull("dest") }
                            ?: ""),
                        "amount" to (backStackEntry.arguments?.read { getStringOrNull("amount") }
                            ?: "")
                    )
                )
            }
            navController.navigateUp()
        }

        val viewModel = koinViewModel<CurrencyTransferViewModel>()

        if (!backStackEntry.savedStateHandle.contains("foo")) {
            viewModel.init(amount!!, sourceId!!, destId!!, result)
            backStackEntry.savedStateHandle["foo"] = true
        }

        val entry = remember(backStackEntry) {
            navController.getBackStackEntry(TransactionEditScreen.EditorScreen.routeTemplate)
        }
        val schedule = entry.arguments?.read { getBooleanOrNull("schedule") } == true

        val transactionEditViewModel = if (schedule)
            koinViewModel<ScheduledTransactionEditViewModel>(viewModelStoreOwner = entry)
        else
            koinViewModel<TransactionEditViewModel>(viewModelStoreOwner = entry)

        val uiState = viewModel.uiState.collectAsState(initial = CurrencyTransferUiState.EMPTY)

        val rateField = remember(uiState.value.exchangeRateText) {
            mutableStateOf(uiState.value.exchangeRateText)
        }
        val destAmountField = remember(uiState.value.amountText) {
            mutableStateOf(uiState.value.amountText)
        }

        CurrencyTransferDialogContent(
            modifier = Modifier.padding(16.dp),
            state = uiState,
            rate = rateField,
            onRateChange = {
                rateField.value = it
                viewModel.updateRate(it)
            },
            onRateRefresh = viewModel::refreshRate,
            destAmount = destAmountField,
            onDestAmountChange = {
                destAmountField.value = it
                viewModel.updateAmount(it)
            },
            onConfirm = {
                transactionEditViewModel.confirmTransfer(viewModel.destAmount.value) { hadChanges ->
                    val stack = navController.currentBackStack.value
                    if (stack.size > 1)
                        stack[stack.size - 2].savedStateHandle["changed"] = hadChanges
                    // Popping current and transaction edit
                    navController.popBackStack()
                    navController.popBackStack()
                }
            },
            onDismiss = { navController.navigateUp() }
        )

        RefreshCurrencyRateState(uiState)
    }

    composable(route = TransactionEditScreen.TransactionImagesScreen.route) {
        val transactionEditViewModel =
            koinViewModel<TransactionEditViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)

        TransactionImagesScreen(
            viewModel = transactionEditViewModel,
            onGoBack = { navController.navigateUp() }
        )
    }

    dialog(
        route = TransactionEditScreen.TransactionLocation.routeTemplate,
        arguments = listOf(
            navArgument("latitude") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("longitude") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("temp") {
                type = NavType.BoolType
                defaultValue = true
            }
        )
    ) { backStackEntry ->
        val latitude = backStackEntry.arguments?.read {
            if (contains("latitude"))
                getStringOrNull("latitude")?.toDoubleOrNull()
            else
                null
        }
        val longitude = backStackEntry.arguments?.read {
            if (contains("latitude"))
                getStringOrNull("longitude")?.toDoubleOrNull()
            else
                null
        }
        val temp = backStackEntry.arguments?.read { getBooleanOrNull("temp") } != false

        val locationsFlow = if (latitude == null)
            koinViewModel<CurrentLocationViewModel>(viewModelStoreOwner = backStackEntry).locations
        else
            flowOf()

        LocationSelectionDialog(
            modifier = Modifier.fillMaxSize(),
            lat = latitude,
            lon = longitude,
            temp,
            locationsFlow,
            onConfirm = { lat, lon ->
                val value = DoubleArray(2)
                value[0] = lat
                value[1] = lon
                navController.previousBackStackEntry?.savedStateHandle?.set("location", value)
                navController.navigateUp()
            },
            onDismiss = { navController.navigateUp() }
        )
    }
}