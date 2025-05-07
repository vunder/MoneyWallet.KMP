package ru.alexeystarchikov.moneywallet.accounts

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_details_projection
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.AccountGroupEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.AccountProjectionViewModel
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountsScreen
import ru.alexeystarchikov.moneywallet.accounts.presentation.ProjectionContent
import ru.alexeystarchikov.moneywallet.accounts.presentation.details.accountDetailsNavigation
import ru.alexeystarchikov.moneywallet.accounts.presentation.edit.AccountEditScreen
import ru.alexeystarchikov.moneywallet.accounts.presentation.group.AccountGroupEditScreen
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUuidOrNull
import ru.alexeystarchikov.moneywallet.helpers.roundBy
import ru.alexeystarchikov.moneywallet.helpers.toDouble
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel

@OptIn(ExperimentalMaterial3Api::class)
fun NavGraphBuilder.accountsNavigation(
    navController: NavHostController
) {
    composable(
        route = AccountsScreen.AccountEdit.route + "/{accountId}",
        arguments = listOf(navArgument("accountId") { type = NavType.StringType })
    ) { backStackEntry ->
        val accountId = remember(backStackEntry) {
            backStackEntry.arguments?.read { getUuidOrNull("accountId") } ?: emptyGuid()
        }
        val viewModel = koinViewModel<AccountEditViewModel>(viewModelStoreOwner = backStackEntry)
        viewModel.setId(accountId)

        var amountDialogValue by remember { mutableStateOf<BigDecimal?>(null) }
        var amountSetCallback by remember { mutableStateOf<(BigDecimal) -> Unit>({}) }
        if (amountDialogValue != null) {
            val amountViewModel: AmountViewModel = koinViewModel()
            val currency by viewModel.currency.collectAsState()

            amountViewModel.setup(
                amountDialogValue!!.roundBy(currency.digits * 2),
                currency.digits,
                false
            )

            BasicAlertDialog(onDismissRequest = { amountDialogValue = null }) {
                AmountSelectDialogContent(
                    viewModel = amountViewModel,
                    onDismiss = { amountDialogValue = null },
                    onAmountSelected = {
                        amountSetCallback(amountViewModel.getCurrentNumber())
                        amountDialogValue = null
                    }
                )
            }
        }

        val coroutineScope = rememberCoroutineScope()
        AccountEditScreen(
            viewModel = viewModel,
            onAmountClick = {
                amountDialogValue = viewModel.getBalanceValue()
                amountSetCallback = viewModel::setBalance
            },
            onInterestClick = {
                amountDialogValue = BigDecimal.fromDouble(viewModel.getInterestRateValue())
                amountSetCallback = { x -> viewModel.setInterestRateValue(x.toDouble()) }
            },
            onIncomeTaxClick = {
                amountDialogValue = BigDecimal.fromDouble(viewModel.getIncomeTaxValue())
                amountSetCallback = { x -> viewModel.setIncomeTaxValue(x.toDouble()) }
            },
            onCreditLimitClick = {
                amountDialogValue = viewModel.getCreditLimitValue()
                amountSetCallback = viewModel::setCreditLimitValue
            },
            onOverdraftClick = {
                amountDialogValue = viewModel.getOverdraftValue()
                amountSetCallback = viewModel::setOverdraftValue
            },
            onGoBack = {
                coroutineScope.launch {
                    navController.popBackStack()
                }
            }
        )
    }

    composable(
        route = AccountsScreen.AccountGroupEdit.route + "/{accountGroupId}",
        arguments = listOf(navArgument("accountGroupId") { type = NavType.StringType })
    ) { backStackEntry ->
        val accountGroupId = remember(backStackEntry) {
            backStackEntry.arguments?.read { getUuidOrNull("accountGroupId") } ?: emptyGuid()
        }
        val viewModel =
            koinViewModel<AccountGroupEditViewModel>(viewModelStoreOwner = backStackEntry)
        viewModel.setGroupId(accountGroupId)

        val coroutineScope = rememberCoroutineScope()
        AccountGroupEditScreen(
            viewModel = viewModel,
            onGoBack = {
                coroutineScope.launch {
                    navController.popBackStack()
                }
            }
        )
    }

    composable(
        route = AccountsScreen.AccountProjection.route + "/{accountId}",
        arguments = listOf(navArgument("accountId") { type = NavType.StringType })
    ) { backStackEntry ->
        val accountId = remember(backStackEntry) {
            backStackEntry.arguments?.read { getUuidOrNull("accountId") } ?: emptyGuid()
        }
        val viewModel =
            koinViewModel<AccountProjectionViewModel>(viewModelStoreOwner = backStackEntry)
        viewModel.setAccountId(accountId)

        Scaffold(
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        val accountName by viewModel.accountName.collectAsState()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = stringResource(Res.string.account_details_projection))
                            Icon(
                                Icons.Default.KeyboardDoubleArrowRight,
                                null,
//                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            Text(text = accountName)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                )
            }
        ) { contentPadding ->
            val monthsCount by viewModel.monthsCount.collectAsState()
            val factor = remember(monthsCount) {
                if (monthsCount < 12) (monthsCount - 1).toFloat() else (monthsCount / 12.0f) + 10
            }
            val projection by viewModel.projection.collectAsState(initial = persistentListOf())

            ProjectionContent(
                modifier = Modifier.padding(contentPadding),
                factor = factor,
                onFactorChanged = viewModel::setFactor,
                projection = projection
            )
        }
    }

    accountDetailsNavigation(navController = navController)
}