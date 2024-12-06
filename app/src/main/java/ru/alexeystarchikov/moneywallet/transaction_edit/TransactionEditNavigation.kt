package ru.alexeystarchikov.moneywallet.transaction_edit

import android.annotation.SuppressLint
import android.net.Uri
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.benasher44.uuid.Uuid
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.zip
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.application.ScanQrCodeViewModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.parseReceipt
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountListViewModel
import ru.alexeystarchikov.moneywallet.map.presentation.LocationSelectionDialog
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsScreen
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.CategoryAndAccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditCategoryDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditProjectDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditReceiverDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ProjectSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ReceiverSelectDialogContent
import ru.alexeystarchikov.moneywallet.transaction_edit.application.CurrencyTransferViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.CurrentLocationViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ScheduledTransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.SplitEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.BigDecimalNavType
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.LocationData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.NavTypeDouble
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitSumAmount
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.UUIDNavType
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.CurrencyTransferDialogContent
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.RefreshCurrencyRateState
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.SplitEditDialogContent
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.TransactionEditBackHandler
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.TransactionEditScreen
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.TransactionImagesScreen
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import java.math.BigDecimal
import java.math.BigInteger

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

@SuppressLint("RestrictedApi")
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
                type = UUIDNavType()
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
                type = UUIDNavType()
                defaultValue = null
                nullable = true
            },
            navArgument("category") {
                type = UUIDNavType()
                defaultValue = null
                nullable = true
            },
            navArgument("project") {
                type = UUIDNavType()
                defaultValue = null
                nullable = true
            },
            navArgument("amount") {
                type = BigDecimalNavType()
                defaultValue = BigDecimal.ZERO
                nullable = false
            },
            navArgument("shortcutId") {
                type = NavType.StringType
                defaultValue = null
                nullable = true
            },
        )
    ) { backStackEntry ->
        val transactionId =
            backStackEntry.arguments?.getString("transaction")?.toUUID() ?: emptyGuid()
        val schedule = backStackEntry.arguments?.getBoolean("schedule") ?: false
        val scheduleRegular = backStackEntry.arguments?.getBoolean("scheduleRegular") ?: false
        val editAndExecute = backStackEntry.arguments?.getBoolean("editAndExecute") ?: false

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
            if (backStackEntry.arguments?.containsKey("shortcutId") == true) {
                (backStackEntry.arguments?.getSerializable("atDate") as? LocalDate)?.let {
                    transactionEditViewModel.setDate(it)
                    transactionEditViewModel.discardChanges()
                }
                (backStackEntry.arguments?.getSerializable("receiver") as? Uuid)?.let {
                    transactionEditViewModel.receiverId = it
                    transactionEditViewModel.discardChanges()
                }
                (backStackEntry.arguments?.getSerializable("category") as? Uuid)?.let {
                    transactionEditViewModel.categoryId = it
                    transactionEditViewModel.discardChanges()
                }
                (backStackEntry.arguments?.getSerializable("project") as? Uuid)?.let {
                    transactionEditViewModel.projectId = it
                    transactionEditViewModel.discardChanges()
                }
                backStackEntry.arguments?.getString("memo")?.let {
                    transactionEditViewModel.setMemo(Uri.decode(it))
                    transactionEditViewModel.discardChanges()
                }
                backStackEntry.arguments?.getString("contact")?.let {
                    transactionEditViewModel.setContact(Uri.decode(it))
                    transactionEditViewModel.discardChanges()
                }
                (backStackEntry.arguments?.getSerializable("amount") as? BigDecimal)?.let {
                    transactionEditViewModel.amount = it
                    transactionEditViewModel.discardChanges()
                }
                backStackEntry.arguments?.getString("tags")?.let {
                    val tags = Uri.decode(it).split('|')
                    tags.forEach { t -> transactionEditViewModel.addTag(t) }
                    transactionEditViewModel.discardChanges()
                }
            }
            backStackEntry.arguments?.getString("qr")?.let {
                if (it.isNotBlank()) {
                    Log.d("", "Receipt info within TransactionNavigation $it")
                    CoroutineScope(Dispatchers.IO).launch {
                        transactionEditViewModel.handleReceiptInfo(it.parseReceipt())
                    }
                }
            }
            backStackEntry.savedStateHandle["foo"] = true
        }

        backStackEntry.PassViaState<BigDecimal>("amount") { transactionEditViewModel.amount = it }
        backStackEntry.PassViaState<Uuid>("account") { transactionEditViewModel.accountId = it }
        backStackEntry.PassViaState<Uuid>("category") { transactionEditViewModel.categoryId = it }
        backStackEntry.PassViaState<Uuid>("other-account") {
            transactionEditViewModel.otherAccountId = it
        }
        backStackEntry.PassViaState<Uuid>("project") { transactionEditViewModel.projectId = it }
        backStackEntry.PassViaState<Uuid>("receiver") { transactionEditViewModel.receiverId = it }
        backStackEntry.PassViaState<DoubleArray>("location") {
            transactionEditViewModel.setManualLocation(
                it[0],
                it[1]
            )
        }

        val sourceAccount = transactionEditViewModel.sourceAccount.collectAsState(initial = null)
        val hasChanges = transactionEditViewModel.hasChanges.collectAsState()
        val localContext = LocalContext.current

        TransactionEditBackHandler(value = hasChanges) {
            transactionEditViewModel.discardChanges()
            navController.previousBackStackEntry?.savedStateHandle?.set("changed", false)
            navController.navigateUp()
        }

        val coroutineScope = rememberCoroutineScope()

        TransactionEditScreen(
            viewModel = transactionEditViewModel,
            scanViewModel = scanViewModel,
            onAmountChangeRequest = {
                navController.navigate(
                    TransactionEditScreen.AmountScreen.edit(
                        amount = transactionEditViewModel.amount,
                        currencyId = transactionEditViewModel.getCurrencyId() ?: emptyGuid(),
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
                        result = if (otherAmount == BigDecimal.ZERO) null else otherAmount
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
                            TransactionEditScreen.TransactionLocation.select(it.lat, it.lon, false)
                        )

                    else ->
                        navController.navigate(TransactionEditScreen.TransactionLocation.select())
                }

            },
            onGoBack = { hadChanges, force ->
                if (force && hadChanges != null)
                    navController.previousBackStackEntry?.savedStateHandle?.set(
                        "changed",
                        hadChanges
                    )
                else
                    navController.previousBackStackEntry?.savedStateHandle?.remove<Boolean>("changed")

                if (force)
                // Force "back" to skip transaction changes back handler
                    navController.navigateUp()
                else
                    (localContext as? ComponentActivity)?.onBackPressedDispatcher?.onBackPressed()
                        ?: navController.navigateUp()
            }
        )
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
        val selectedId = backStackEntry.arguments?.getString("account")?.toUUID()

        AccountSelectDialogContent(
            accounts = accounts,
            onAccountSelected = {
                accountListViewModel.setAccountId(it.id)
                navController.previousBackStackEntry?.savedStateHandle?.set("account", it.id)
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
//        val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())
//        val topCategories by categoriesViewModel.topFrequentCategories.collectAsState(initial = persistentListOf())
//        val accounts by accountListViewModel.accounts.collectAsState(initial = persistentListOf())
        val selectedCategoryId = backStackEntry.arguments?.getString("category")?.toUUID()
        val selectedAccountId = backStackEntry.arguments?.getString("account")?.toUUID()

//        val activateCategorySearch by categoriesViewModel.activateCategorySearch.collectAsState()
//        val lastUsedCategoryId by categoriesViewModel.lastUsedCategoryId.collectAsState(null)
//        val lastUsedTransferAccountId by categoriesViewModel.lastUsedTransferAccountId.collectAsState(
//            null
//        )

        val result by combine(
            categoriesViewModel.categories.zip(categoriesViewModel.topFrequentCategories)
            { p1, p2 -> p1 to p2 },
            accountListViewModel.accounts,
            categoriesViewModel.activateCategorySearchFlow,
            categoriesViewModel.lastUsedCategoryId.zip(categoriesViewModel.lastUsedTransferAccountId)
            { p1, p2 -> p1 to p2 }
        ) { (p1, p2), p3, p4, (p5, p6) ->
            CategoryAndAccountSelectorModel(
                p1,
                p2,
                p3,
                p4,
                p5,
                p6
            )
        }.collectAsState(EmptyCategoryAndAccountSelectorModel)

        CategoryAndAccountSelectDialogContent(
            topCategories = result.topFrequentCategories,
            categories = result.categories,
            onFilterChange = categoriesViewModel::setFilter,
            accounts = result.accounts,
            onCategorySelect = {
                categoriesViewModel.setLastUsedCategoryId(it.id)
                navController.previousBackStackEntry?.savedStateHandle?.set("category", it.id)
                navController.navigateUp()
            },
            onAccountSelect = {
                categoriesViewModel.setLastUsedTransferAccountId(it.id)
                navController.previousBackStackEntry?.savedStateHandle?.set(
                    "other-account",
                    it.id
                )
                navController.navigateUp()
            },
            searchActive = result.activateCategorySearch,
            selectedCategory = selectedCategoryId ?: result.lastUsedCategoryId,
            selectedAccount = selectedAccountId ?: result.lastUsedTransferAccountId,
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
                val category = categoriesViewModel.add(name, description, income, parent)
                entry.savedStateHandle["category"] = category.id
                navController.popBackStack(
                    TransactionEditScreen.EditorScreen.routeTemplate,
                    false
                )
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
        val selectedProject = backStackEntry.arguments?.getString("project")?.toUUID()
        val projectsViewModel = koinViewModel<ProjectsViewModel>()
        val projects by projectsViewModel.projectsTree.collectAsState(initial = persistentListOf())
        val activateProjectSearch by projectsViewModel.activateProjectSearch.collectAsState()

        ProjectSelectDialogContent(
            projects = projects,
            scrollToItem = selectedProject,
            onQueryChange = projectsViewModel::setQuery,
            onSelected = {
                projectsViewModel.setLastUsedProjectId(it.id)
                navController.previousBackStackEntry?.savedStateHandle?.set("project", it.id)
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

        EditProjectDialog("", "", null, extendedProjects,
            onConfirm = { name, description, parent ->
                val project = projectsViewModel.add(name, description, parent)
                entry.savedStateHandle["project"] = project.id
                navController.popBackStack(
                    TransactionEditScreen.EditorScreen.routeTemplate,
                    false
                )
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
        val useLocation = backStackEntry.arguments?.getBoolean("useLocation") ?: false
        val selectedReceiver = backStackEntry.arguments?.getString("receiver")?.toUUID()

        val receiversViewModel = koinViewModel<ReceiversViewModel>()
        receiversViewModel.setUseLocation(useLocation)
        val receivers by receiversViewModel.receivers.collectAsState(initial = persistentListOf())
        val closestReceivers by receiversViewModel.closestReceivers.collectAsState(initial = persistentListOf())
        val activateReceiverSearch by receiversViewModel.activateReceiverSearch.collectAsState()

        ReceiverSelectDialogContent(
            closestReceivers = closestReceivers,
            receivers = receivers,
            scrollToItem = selectedReceiver,
            onQueryChange = receiversViewModel::setQuery,
            onSelected = {
                navController.previousBackStackEntry?.savedStateHandle?.set("receiver", it.id)
                navController.navigateUp()
            },
            isSearchActive = activateReceiverSearch,
            onAddReceiver = { navController.navigate(TransactionEditScreen.AddReceiverScreen.route) }
        )
    }

    dialog(route = TransactionEditScreen.AddReceiverScreen.route) { backStackEntry ->
        val receiversViewModel = koinViewModel<ReceiversViewModel>()
        val entry = remember(backStackEntry) {
            navController.getBackStackEntry(TransactionEditScreen.EditorScreen.routeTemplate)
        }

        EditReceiverDialog("", "",
            onConfirm = { name, description ->
                val receiver = receiversViewModel.add(name, description)
                entry.savedStateHandle["receiver"] = receiver.id
                navController.popBackStack(
                    TransactionEditScreen.EditorScreen.routeTemplate,
                    false
                )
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
            navArgument("currencyId") {
                type = NavType.StringType
            },
            navArgument("isNegative") {
                type = NavType.BoolType
            },
        )
    ) { backStackEntry ->
        val amountViewModel = koinViewModel<AmountViewModel>()

        if (!backStackEntry.savedStateHandle.contains("foo")) {
            val amount = backStackEntry.arguments?.getString("amount")?.let {
                val parts = it.split('|')
                BigDecimal(BigInteger(parts[0]), parts[1].toInt())
            } ?: BigDecimal.ZERO
            val currencyId =
                backStackEntry.arguments?.getString("currencyId")?.toUUID() ?: emptyGuid()
            val isNegative = backStackEntry.arguments?.getBoolean("isNegative") ?: true

            amountViewModel.setup(
                amount = amount,
                currencyId = currencyId,
                isNegative = isNegative,
                signUsage = NegativeSignUsage.DontCare
            )

            backStackEntry.savedStateHandle["foo"] = true
        }

        AmountSelectDialogContent(
            viewModel = amountViewModel,
            onDismiss = { navController.navigateUp() },
            onAmountSelected = {
                navController.previousBackStackEntry?.savedStateHandle?.set(
                    "amount",
                    amountViewModel.currentNumber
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
        val edit = backStackEntry.arguments?.getBoolean("edit") ?: false
        val splitId = backStackEntry.arguments?.getString("split")?.toUUID() ?: Uuid.randomUUID()
        val categoryId = backStackEntry.arguments?.getString("category")?.toUUID()
        val projectId = backStackEntry.arguments?.getString("project")?.toUUID()
        val currencyId = backStackEntry.arguments?.getString("currency")?.toUUID()
        val amount = backStackEntry.arguments?.getString("amount")?.let {
            val parts = it.split('|')
            BigDecimal(BigInteger(parts[0]), parts[1].toInt())
        } ?: BigDecimal.ZERO
        val memoValue = backStackEntry.arguments?.getString("memo") ?: ""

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

        backStackEntry.PassViaState<BigDecimal>("amount") {
            splitEditViewModel.setAmount(it)
        }

        val entry = remember(backStackEntry) {
            navController.getBackStackEntry(TransactionEditScreen.EditorScreen.routeTemplate)
        }
        val schedule = entry.arguments?.getBoolean("schedule") ?: false

        val transactionEditViewModel = if (schedule)
            koinViewModel<ScheduledTransactionEditViewModel>(viewModelStoreOwner = entry)
        else
            koinViewModel<TransactionEditViewModel>(viewModelStoreOwner = entry)

        val categoryName = splitEditViewModel.categoryName.collectAsState()
        val projectName = splitEditViewModel.projectName.collectAsState()
        val amountText = splitEditViewModel.amountText.collectAsState()
        val memo = splitEditViewModel.memo.collectAsState()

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
                navController.navigate(
                    TransactionEditScreen.AmountSplitScreen.edit(
                        splitEditViewModel.amount.value,
                        splitEditViewModel.currencyId.value ?: emptyGuid(),
                        splitEditViewModel.isNegative
                    )
                )
            },
            memo,
            onMemoChange = splitEditViewModel::setMemo,
            onDismiss = { navController.navigateUp() },
            onSave = {
                splitEditViewModel.checkAmount()
                transactionEditViewModel.editSplit(
                    splitId = splitId,
                    categoryId = splitEditViewModel.getCategoryId(),
                    projectId = splitEditViewModel.getProjectId(),
                    amount = splitEditViewModel.amount.value,
                    memo = splitEditViewModel.memo.value
                )
                navController.navigateUp()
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
        val categoryId = backStackEntry.arguments?.getString("category")?.toUUID()

        val splitEditViewModel =
            koinViewModel<SplitEditViewModel>(viewModelStoreOwner = navController.previousBackStackEntry!!)

        val categoriesViewModel = koinViewModel<CategorySelectViewModel>()
//        val topCategories by categoriesViewModel.topFrequentCategories.collectAsState(initial = persistentListOf())
//        val categories by categoriesViewModel.categories.collectAsState(initial = persistentListOf())
//        val lastUsedCategoryId by categoriesViewModel.lastUsedCategoryId.collectAsState(null)
//        val activateCategorySearch by categoriesViewModel.activateCategorySearch.collectAsState()

        val result by combine(
            categoriesViewModel.categories.zip(categoriesViewModel.topFrequentCategories)
            { p1, p2 -> p1 to p2 },
            categoriesViewModel.activateCategorySearch,
            categoriesViewModel.lastUsedCategoryId.zip(categoriesViewModel.lastUsedTransferAccountId)
            { p1, p2 -> p1 to p2 }
        ) { (p1, p2), p4, (p5, p6) ->
            CategoryAndAccountSelectorModel(
                p1,
                p2,
                persistentListOf(),
                p4,
                p5,
                p6
            )
        }.collectAsState(EmptyCategoryAndAccountSelectorModel)

        CategoryAndAccountSelectDialogContent(
            topCategories = result.topFrequentCategories,
            categories = result.categories,
            onFilterChange = categoriesViewModel::setFilter,
            onCategorySelect = {
                categoriesViewModel.setLastUsedCategoryId(it.id)
                splitEditViewModel.setCategoryId(
                    it.id,
                    it is CategoryUiModel.IncomeCategoryUiModel
                )
                navController.navigateUp()
            },
            searchActive = result.activateCategorySearch,
            selectedCategory = categoryId ?: result.lastUsedCategoryId,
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
        val projectId = backStackEntry.arguments?.getString("project")?.toUUID()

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
            navArgument("currencyId") {
                type = NavType.StringType
            },
            navArgument("isNegative") {
                type = NavType.BoolType
            },
        )
    ) { backStackEntry ->
        val amountViewModel = koinViewModel<AmountViewModel>()

        if (!backStackEntry.savedStateHandle.contains("foo")) {
            val amount = backStackEntry.arguments?.getString("amount")?.let {
                val parts = it.split('|')
                BigDecimal(BigInteger(parts[0]), parts[1].toInt())
            } ?: BigDecimal.ZERO
            val currencyId =
                backStackEntry.arguments?.getString("currencyId")?.toUUID() ?: emptyGuid()
            val isNegative = backStackEntry.arguments?.getBoolean("isNegative") ?: true

            amountViewModel.setup(
                amount = amount,
                currencyId = currencyId,
                isNegative = isNegative,
                signUsage = NegativeSignUsage.DontCare
            )

            backStackEntry.savedStateHandle["foo"] = true
        }

        AmountSelectDialogContent(
            viewModel = amountViewModel,
            onDismiss = { navController.navigateUp() },
            onAmountSelected = {
                navController.previousBackStackEntry?.savedStateHandle?.set(
                    "amount",
                    amountViewModel.currentNumber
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
        val sourceId = backStackEntry.arguments?.getString("source")?.toUUID()
        val destId = backStackEntry.arguments?.getString("dest")?.toUUID()
        val amount = backStackEntry.arguments?.getString("amount")?.let {
            val parts = it.split('|')
            BigDecimal(BigInteger(parts[0]), parts[1].toInt())
        }
        val result = backStackEntry.arguments?.getString("result")?.let {
            val parts = it.split('|')
            BigDecimal(BigInteger(parts[0]), parts[1].toInt())
        }

        if (sourceId == null || destId == null || amount == null) {
            val snackbarHostState = LocalSnackbarHostState.current
            LaunchedEffect(Unit) {
                snackbarHostState.showSnackbar("Cannot process with wrong transfer arguments")
                CrashesHelper.logError(
                    Throwable("wrong transfer"),
                    "currency-transfer-navigation",
                    mutableMapOf(
                        "sourceId" to (backStackEntry.arguments?.getString("source") ?: ""),
                        "destId" to (backStackEntry.arguments?.getString("dest") ?: ""),
                        "amount" to (backStackEntry.arguments?.getString("amount") ?: "")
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
        val schedule = entry.arguments?.getBoolean("schedule") ?: false

        val transactionEditViewModel = if (schedule)
            koinViewModel<ScheduledTransactionEditViewModel>(viewModelStoreOwner = entry)
        else
            koinViewModel<TransactionEditViewModel>(viewModelStoreOwner = entry)

        val sourceCode = viewModel.currencyCode().collectAsState()
        val destCode = viewModel.rateCode().collectAsState()
        val rateText = viewModel.rateText().collectAsState()
        val sourceAmountText = viewModel.sourceAmountText().collectAsState(initial = "")
        val sourceCurrency = viewModel.sourceCurrency.collectAsState()
        val destCurrency = viewModel.destCurrency.collectAsState()
        val destAmountText = viewModel.destAmountText().collectAsState(initial = "")
        val refreshState = viewModel.refreshRateState.collectAsState()

        CurrencyTransferDialogContent(
            modifier = Modifier.padding(16.dp),
            sourceCode = sourceCode,
            destCode = destCode,
            rate = rateText,
            onRateChange = viewModel::updateRate,
            onRateRefresh = viewModel::refreshRate,
            refreshRateState = refreshState,
            sourceCurrency = sourceCurrency,
            destCurrency = destCurrency,
            sourceAmount = sourceAmountText,
            destAmount = destAmountText,
            onDestAmountChange = viewModel::updateAmount,
            onConfirm = {
                val hadChanges =
                    transactionEditViewModel.confirmTransfer(viewModel.destAmount().value)
                val stack = navController.currentBackStack.value
                if (stack.size > 1)
                    stack[stack.size - 2].savedStateHandle["changed"] = hadChanges
                // Popping current and transaction edit
                navController.popBackStack()
                navController.popBackStack()
            },
            onDismiss = { navController.navigateUp() }
        )

        RefreshCurrencyRateState(refreshState)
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
                type = NavTypeDouble()
                nullable = true
            },
            navArgument("longitude") {
                type = NavTypeDouble()
                nullable = true
            },
            navArgument("temp") {
                type = NavType.BoolType
                defaultValue = true
            }
        )
    ) { backStackEntry ->
        val latitude = if (backStackEntry.arguments?.containsKey("latitude") == true)
            backStackEntry.arguments?.getDouble("latitude")
        else
            null
        val longitude = if (backStackEntry.arguments?.containsKey("latitude") == true)
            backStackEntry.arguments?.getDouble("longitude")
        else
            null
        val temp = backStackEntry.arguments?.getBoolean("temp") ?: true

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