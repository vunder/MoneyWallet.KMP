package ru.alexeystarchikov.moneywallet.accounts

import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.application.AccountGroupEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountRoutes
import ru.alexeystarchikov.moneywallet.accounts.presentation.details.accountDetailsNavigation
import ru.alexeystarchikov.moneywallet.accounts.presentation.edit.AccountEditScreen
import ru.alexeystarchikov.moneywallet.accounts.presentation.group.AccountGroupEditScreen
import ru.alexeystarchikov.moneywallet.extensions.roundBy
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.projection.accountProjectionNavigation
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel

@OptIn(ExperimentalMaterial3Api::class)
fun NavGraphBuilder.accountsNavigation(
    navController: NavHostController
) {
    composable<AccountRoutes.Edit> { backStackEntry ->
        val route = backStackEntry.toRoute<AccountRoutes.Edit>()
        val viewModel = koinViewModel<AccountEditViewModel>(viewModelStoreOwner = backStackEntry)
        viewModel.setId(route.accountId.toUUID())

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

    composable<AccountRoutes.EditGroup> { backStackEntry ->
        val route = backStackEntry.toRoute<AccountRoutes.EditGroup>()
        val viewModel =
            koinViewModel<AccountGroupEditViewModel>(viewModelStoreOwner = backStackEntry)
        viewModel.setGroupId(route.accountGroupId.toUUID())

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

    accountProjectionNavigation(navController)

    accountDetailsNavigation(navController = navController)
}
