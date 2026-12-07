package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.source
import kotlinx.io.buffered
import kotlinx.io.readByteArray
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_create_title
import moneywallet.composeapp.generated.resources.account_edit_has_changed
import moneywallet.composeapp.generated.resources.account_edit_initial_balance_transaction_memo
import moneywallet.composeapp.generated.resources.account_edit_title
import moneywallet.composeapp.generated.resources.account_group_edit_cancel_changes
import moneywallet.composeapp.generated.resources.account_group_edit_confirm_cancel
import moneywallet.composeapp.generated.resources.baseline_save_24
import moneywallet.composeapp.generated.resources.dialog_no
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.accounts.application.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.domain.ByteArrayWrapper
import ru.alexeystarchikov.moneywallet.accounts.presentation.group.AccountGroupEditBackHandler
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.BackNavigationButton
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

@Composable
fun AccountEditScreen(
    viewModel: AccountEditViewModel,
    onAmountClick: () -> Unit,
    onInterestClick: (Int) -> Unit,
    onInterestTierFromClick: (Int) -> Unit,
    onIncomeTaxClick: () -> Unit,
    onCreditLimitClick: () -> Unit,
    onOverdraftClick: () -> Unit,
    unsavedChangesGuard: UnsavedChangesGuard,
    onGoBack: () -> Unit
) {
    val snackbarHostState = LocalSnackbarHostState.current

    val changedState = viewModel.changed.collectAsState()
    LaunchedEffect(unsavedChangesGuard, changedState.value) {
        unsavedChangesGuard.hasChanges = changedState.value
    }
    DisposableEffect(unsavedChangesGuard) {
        onDispose { unsavedChangesGuard.reset() }
    }
    AccountGroupEditBackHandler(changedState) {
        unsavedChangesGuard.runOrAsk(onGoBack)
    }
    if (unsavedChangesGuard.pending != null) {
        AlertDialog(
            onDismissRequest = unsavedChangesGuard::dismiss,
            title = { Text(stringResource(Res.string.account_edit_has_changed)) },
            text = { Text(stringResource(Res.string.account_group_edit_cancel_changes)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.discardChanges()
                    unsavedChangesGuard.confirm()
                }) {
                    Text(stringResource(Res.string.account_group_edit_confirm_cancel))
                }
            },
            dismissButton = {
                TextButton(onClick = unsavedChangesGuard::dismiss) {
                    Text(stringResource(Res.string.dialog_no))
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.imePadding() // for iOS
        ,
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
                    BackNavigationButton(onClick = { unsavedChangesGuard.runOrAsk(onGoBack) })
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
                Icon(painterResource(Res.drawable.baseline_save_24), null)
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

//        val scope = rememberCoroutineScope()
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
        val launcher = rememberFilePickerLauncher(type = FileKitType.Image) { pickedFile ->
            pickedFile?.source()?.use {
                viewModel.setImage(it.buffered().readByteArray())
            }
        }

        val balanceText by viewModel.balanceText.collectAsState()
        val isOpen by viewModel.isOpen.collectAsState()
        val considerBalance by viewModel.considerBalance.collectAsState()
        val currency by viewModel.currency.collectAsState()
        val interestTiers by viewModel.interestTierTexts.collectAsState()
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
            onImageClick = { launcher.launch() },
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

            interestTiers = interestTiers,
            onInterestRateClick = onInterestClick,
            onInterestTierFromClick = onInterestTierFromClick,
            onAddInterestTier = viewModel::addInterestTier,
            onRemoveInterestTier = viewModel::removeInterestTier,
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
