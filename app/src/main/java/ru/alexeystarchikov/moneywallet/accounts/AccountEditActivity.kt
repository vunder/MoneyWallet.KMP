package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.accounts.presentation.edit.AccountEditScreen
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.accounts.application.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import java.math.BigDecimal
import java.math.MathContext
import java.util.*

@AndroidEntryPoint
class AccountEditActivity : ComposableActivityBase() {
    private val viewModel by viewModels<AccountEditViewModel>()

    override fun onSettingContent(savedInstanceState: Bundle?) {
        super.onSettingContent(savedInstanceState)

        val accountId = intent?.extras?.getUUID(EXTRA_ACCOUNT_ID) ?: emptyGuid()
        val accountType = AccountType.fromInt(intent?.extras?.getInt(EXTRA_ACCOUNT_TYPE) ?: 0)

        viewModel.setId(accountId)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun ScreenContent() {
        var amountDialogValue by remember { mutableStateOf<BigDecimal?>(null) }
        var amountSetCallback by remember { mutableStateOf<(BigDecimal) -> Unit>({}) }
        if (amountDialogValue != null) {
            val amountViewModel: AmountViewModel = hiltViewModel()
            val currency by viewModel.currency.collectAsState()

            amountViewModel.setup(
                amountDialogValue!!.round(MathContext(currency.digits * 2)),
                currency.id,
                false,
                NegativeSignUsage.DontCare
            )

            BasicAlertDialog(onDismissRequest = { amountDialogValue = null }) {
                AmountSelectDialogContent(
                    viewModel = amountViewModel,
                    onDismiss = { amountDialogValue = null },
                    onAmountSelected = {
                        amountViewModel.equals()
                        amountSetCallback(amountViewModel.currentNumber)
                        amountDialogValue = null
                    }
                )
            }
        }

        AccountEditScreen(
            viewModel = viewModel,
            onAmountClick = {
                amountDialogValue = viewModel.getBalanceValue()
                amountSetCallback = viewModel::setBalance
            },
            onInterestClick = {
                amountDialogValue = BigDecimal(viewModel.getInterestRateValue())
                amountSetCallback = { x -> viewModel.setInterestRateValue(x.toDouble()) }
            },
            onCreditLimitClick = {
                amountDialogValue = viewModel.getCreditLimitValue()
                amountSetCallback = viewModel::setCreditLimitValue
            },
            onOverdraftClick = {
                amountDialogValue = viewModel.getOverdraftValue()
                amountSetCallback = viewModel::setOverdraftValue
            },
            onGoBack = { onBackPressedDispatcher.onBackPressed() }
        )
    }

    companion object {
        private val EXTRA_ACCOUNT_ID = AccountEditActivity::class.java.name + ".ACCOUNT_ID"
        private val EXTRA_ACCOUNT_TYPE = AccountEditActivity::class.java.name + ".ACCOUNT_TYPE"

        fun newIntent(
            packageContext: Context?,
            accountId: UUID = emptyGuid(),
            type: AccountType = AccountType.Cash
        ): Intent {
            val intent = Intent(packageContext, AccountEditActivity::class.java)
            intent.putUUID(EXTRA_ACCOUNT_ID, accountId)
            intent.putExtra(EXTRA_ACCOUNT_TYPE, type.value)
            return intent
        }
    }
}
