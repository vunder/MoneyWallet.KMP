package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.io.buffered
import kotlinx.io.readByteArray
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_create_title
import moneywallet.composeapp.generated.resources.account_edit_initial_balance_transaction_memo
import moneywallet.composeapp.generated.resources.account_edit_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.accounts.application.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.domain.ByteArrayWrapper
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountEditScreen(
    viewModel: AccountEditViewModel,
    onAmountClick: () -> Unit,
    onInterestClick: () -> Unit,
    onIncomeTaxClick: () -> Unit,
    onCreditLimitClick: () -> Unit,
    onOverdraftClick: () -> Unit,
    onGoBack: () -> Unit
) {
    val snackbarHostState = LocalSnackbarHostState.current

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            val isNewAccount by viewModel.isNewAccount.collectAsState()
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    Text(
                        text = stringResource(
                            if (isNewAccount)
                                Res.string.account_create_title
                            else
                                Res.string.account_edit_title
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        floatingActionButton = {
            AccountSaveErrorSnack(viewModel.saveError)

            val account_edit_initial_balance_transaction_memo =
                stringResource(Res.string.account_edit_initial_balance_transaction_memo)
            FloatingActionButton(onClick = {
                viewModel.save(account_edit_initial_balance_transaction_memo) {
                    onGoBack()
                }
            }) {
                Icon(Icons.Default.Save, null)
            }
        }
    ) { contentPadding ->
        val isNewAccount by viewModel.isNewAccount.collectAsState()
        val name by viewModel.name.collectAsState()
        val type by viewModel.type.collectAsState(AccountType.Cash)
        val currencies by viewModel.currencies.collectAsState()
        val image by viewModel.image.collectAsState(initial = null)
        val imageData = remember(image) {
            ByteArrayWrapper(image)
        }

        val scope = rememberCoroutineScope()
//        val resizeOptions = ResizeOptions(
//            width = 400, // Custom width
//            height = 400, // Custom height
//        )
//        val singleImagePicker = rememberImagePickerLauncher(
//            selectionMode = SelectionMode.Single,
//            scope = scope,
//            resizeOptions = resizeOptions,
//            onResult = { byteArrays ->
//                byteArrays.firstOrNull()?.let {
//                    // Process the selected images' ByteArrays.
//                    viewModel.setImage(it)
//                }
//            }
//        )
        var selectImage by remember { mutableStateOf(false) }
        if (selectImage) {
            val appService = koinInject<AppServices>()
            appService.SelectImage(
                onSelect = {
                    selectImage = false
                    it.buffered().use { b -> viewModel.setImage(b.readByteArray()) }
                },
                onError = {
                    selectImage = false
                }
            )
        }

        val balanceText by viewModel.balanceText.collectAsState()
        val isOpen by viewModel.isOpen.collectAsState()
        val considerBalance by viewModel.considerBalance.collectAsState()
        val currency by viewModel.currency.collectAsState()
        val interestRate by viewModel.interestRate.collectAsState()
        val incomeTax by viewModel.incomeTax.collectAsState()
        val creditLimit by viewModel.creditLimit.collectAsState()
        val gracePeriod by viewModel.gracePeriod.collectAsState()
        val gracePeriodDay by viewModel.gracePeriodDay.collectAsState()
        val overdraft by viewModel.overdraft.collectAsState()
        val startDate by viewModel.startDate.collectAsState()
        val endDate by viewModel.endDate.collectAsState()
        val description by viewModel.description.collectAsState()

        AccountEditContent(
            modifier = Modifier
                .padding(contentPadding)
                .padding(16.dp),
            isNew = isNewAccount,
            image = imageData,
            onImageClick = {
                selectImage = true
//                singleImagePicker.launch()
            },
            onClearImage = { viewModel.setImage(null) },
            type = type,
            onTypeChange = viewModel::setType,
            name = name,
            onNameChange = viewModel::setName,
            currency = currency,
            currencies = currencies,
            onCurrencyChange = { viewModel.setCurrencyId(it.id) },
            balance = balanceText,
            onBalanceClick = onAmountClick,
            isOpen = isOpen,
            onOpenChange = viewModel::setIsOpen,
            consider = considerBalance,
            onConsiderChange = viewModel::setConsiderBalance,

            interestRate = interestRate,
            onInterestRateClick = onInterestClick,
            incomeTax = incomeTax,
            onIncomeTaxClick = onIncomeTaxClick,

            creditLimit = creditLimit,
            onCreditLimitClick = onCreditLimitClick,
            gracePeriod = gracePeriod,
            onGracePeriodChange = viewModel::setGracePeriod,
            gracePeriodDay = gracePeriodDay,
            onGracePeriodDayChange = viewModel::setGracePeriodDay,

            overdraft = overdraft,
            onOverdraftClick = onOverdraftClick,

            startDate = startDate,
            onStartDateChange = viewModel::setStartDate,
            endDate = endDate,
            onEndDateChange = viewModel::setEndDate,

            description = description,
            onDescriptionChange = viewModel::setDescription
        )
    }
}
