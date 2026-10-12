package ru.alexeystarchikov.moneywallet.preferences.transactions.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.AccountText
import moneywallet.composeapp.generated.resources.AmountText
import moneywallet.composeapp.generated.resources.CategoryText
import moneywallet.composeapp.generated.resources.ContactText
import moneywallet.composeapp.generated.resources.MemoText
import moneywallet.composeapp.generated.resources.ProjectText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_access_time_24
import moneywallet.composeapp.generated.resources.baseline_contacts_24
import moneywallet.composeapp.generated.resources.baseline_date_range_24
import moneywallet.composeapp.generated.resources.baseline_location_on_24
import moneywallet.composeapp.generated.resources.baseline_numbers_24
import moneywallet.composeapp.generated.resources.catalogs_tags
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.dialog_permissions_contacts_request_title
import moneywallet.composeapp.generated.resources.dialog_permissions_location_request_title
import moneywallet.composeapp.generated.resources.prefs_trn_activate_category_search
import moneywallet.composeapp.generated.resources.prefs_trn_activate_project_search
import moneywallet.composeapp.generated.resources.prefs_trn_activate_receiver_search
import moneywallet.composeapp.generated.resources.prefs_trn_auto_correct_amount
import moneywallet.composeapp.generated.resources.prefs_trn_auto_correct_amount_description
import moneywallet.composeapp.generated.resources.prefs_trn_auto_fill_all_fields
import moneywallet.composeapp.generated.resources.prefs_trn_auto_fill_fields
import moneywallet.composeapp.generated.resources.prefs_trn_auto_fill_transaction
import moneywallet.composeapp.generated.resources.prefs_trn_auto_fill_transaction_summary
import moneywallet.composeapp.generated.resources.prefs_trn_autogenerate_number
import moneywallet.composeapp.generated.resources.prefs_trn_autogenerate_number_summary
import moneywallet.composeapp.generated.resources.prefs_trn_default_location_usage
import moneywallet.composeapp.generated.resources.prefs_trn_editing_category
import moneywallet.composeapp.generated.resources.prefs_trn_fill_in_split
import moneywallet.composeapp.generated.resources.prefs_trn_fill_in_split_description
import moneywallet.composeapp.generated.resources.prefs_trn_preserve_decimals
import moneywallet.composeapp.generated.resources.prefs_trn_preserve_decimals_summary
import moneywallet.composeapp.generated.resources.prefs_trn_scan_receipt_category
import moneywallet.composeapp.generated.resources.prefs_trn_scan_receipt_fns_login
import moneywallet.composeapp.generated.resources.prefs_trn_scan_receipt_fns_login_description
import moneywallet.composeapp.generated.resources.prefs_trn_scan_receipt_login
import moneywallet.composeapp.generated.resources.prefs_trn_scan_receipt_password
import moneywallet.composeapp.generated.resources.prefs_trn_show_scan_icon
import moneywallet.composeapp.generated.resources.prefs_trn_use_contacts
import moneywallet.composeapp.generated.resources.prefs_trn_view_category
import moneywallet.composeapp.generated.resources.prefs_trn_view_date_format
import moneywallet.composeapp.generated.resources.prefs_trn_view_date_format_titles
import moneywallet.composeapp.generated.resources.prefs_trn_view_date_format_values
import moneywallet.composeapp.generated.resources.prefs_trn_view_show_time
import moneywallet.composeapp.generated.resources.prefs_trn_view_show_time_description
import moneywallet.composeapp.generated.resources.search
import moneywallet.composeapp.generated.resources.splits_text
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.helpers.AutoFillingFieldsHelper
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.CheckboxRow
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSelector
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.preferences.transactions.application.TransactionsPreferencesViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ContactsPermissionRationaleDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.LocationPermissionRationaleDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.OpenAppPermissionSettingsDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableMap
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.NetworkResult
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoServiceFactory
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun TransactionsPreferencesContent(
    modifier: Modifier = Modifier,
    destination: String = ""
) {
    val viewModel = koinViewModel<TransactionsPreferencesViewModel>()
    val preserveDecimals = viewModel.preserveDecimals.collectAsState()
    val showTime = viewModel.showTime.collectAsState()
    val dateFormat = viewModel.dateFormat.collectAsState()
    val transactionAutoFill = viewModel.transactionAutoFill.collectAsState()
    val autoFillingFields = viewModel.autoFillingFields.collectAsState()
    val autoCorrectAmount = viewModel.autoCorrectAmount.collectAsState()
    val useLocationByDefault = viewModel.useLocationByDefault.collectAsState()
    val activateReceiverSearch = viewModel.activateReceiverSearch.collectAsState()
    val activateCategorySearch = viewModel.activateCategorySearch.collectAsState()
    val activateProjectSearch = viewModel.activateProjectSearch.collectAsState()
    val useContacts = viewModel.useContacts.collectAsState()
    val generateTransactionNumber = viewModel.generateTransactionNumber.collectAsState()
    val showQrScanIcon = viewModel.showQrScanIcon.collectAsState()
    val fillSplitsFromReceipt = viewModel.fillSplitsFromReceipt.collectAsState()
    val fnsSignedIn = viewModel.fnsSignedIn.collectAsState()
    val fnsLogin = viewModel.fnsLogin.collectAsState()
    val fnsPassword = viewModel.fnsPassword.collectAsState()
    val transactionTemplateFields by viewModel.transactionTemplateFields.collectAsState()
    val groupTransactions = viewModel.groupTransactions.collectAsState()

    val scrollState = rememberScrollState()
    var fnsLoginItemPosition by remember { mutableFloatStateOf(0f) }
    val permissionsController = koinInject<PermissionsController>()

    var showLocationRationalDialog by rememberSaveable { mutableStateOf(false) }
    var showOpenLocationPermissionsSettingsDialog by rememberSaveable { mutableStateOf(false) }
    if (showLocationRationalDialog) {
        LocationPermissionRationaleDialog(
            onDismiss = { showLocationRationalDialog = false },
            onRequest = {
                showLocationRationalDialog = false
                permissionsController.requestLocationPermission(
                    granted = { viewModel.setUseLocationByDefault(true) },
                    declined = {
                        viewModel.setUseLocationByDefault(false)
                        if (it)
                            showOpenLocationPermissionsSettingsDialog = true
                    }
                )
            },
            onDeny = { showLocationRationalDialog = false }
        )
    }

    if (showOpenLocationPermissionsSettingsDialog) {
        OpenAppPermissionSettingsDialog(
            title = stringResource(Res.string.dialog_permissions_location_request_title),
            onOpen = {
                showOpenLocationPermissionsSettingsDialog = false
                permissionsController.openAppSettings()
            },
            onDecline = {
                showOpenLocationPermissionsSettingsDialog = false
                viewModel.setUseLocationByDefault(false)
            }
        )
    }

    var locationRationalShowed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(useLocationByDefault.value) {
        if (useLocationByDefault.value && !permissionsController.hasLocationPermission() && !locationRationalShowed) {
            if (permissionsController.shouldShowLocationRationalDialog()) {
                showLocationRationalDialog = true
            } else {
                permissionsController.requestLocationPermission(
                    granted = { viewModel.setUseLocationByDefault(true) },
                    declined = {
                        viewModel.setUseLocationByDefault(false)
                        if (it)
                            showOpenLocationPermissionsSettingsDialog = true
                    }
                )
            }
            locationRationalShowed = true
        }
    }

    var showContactsRationalDialog by rememberSaveable { mutableStateOf(false) }
    var showOpenContactsPermissionsSettingsDialog by rememberSaveable { mutableStateOf(false) }
    if (showContactsRationalDialog) {
        ContactsPermissionRationaleDialog(
            onDismiss = { showContactsRationalDialog = false },
            onRequest = {
                showContactsRationalDialog = false
                permissionsController.requestContactsPermission(
                    granted = { viewModel.setUseContacts(true) },
                    declined = {
                        viewModel.setUseContacts(false)
                        if (it)
                            showOpenContactsPermissionsSettingsDialog = true
                    }
                )
            },
            onDeny = { showContactsRationalDialog = false }
        )
    }

    if (showOpenContactsPermissionsSettingsDialog) {
        OpenAppPermissionSettingsDialog(
            title = stringResource(Res.string.dialog_permissions_contacts_request_title),
            onOpen = {
                showOpenContactsPermissionsSettingsDialog = false
                permissionsController.openAppSettings()
            },
            onDecline = {
                showOpenContactsPermissionsSettingsDialog = false
                viewModel.setUseContacts(false)
            }
        )
    }

    var contactsRationalShowed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(useContacts.value) {
        if (useContacts.value && !permissionsController.hasContactsPermission() && !contactsRationalShowed) {
            if (permissionsController.shouldShowContactsRationalDialog()) {
                showContactsRationalDialog = true
            } else {
                permissionsController.requestContactsPermission(
                    granted = { viewModel.setUseContacts(true) },
                    declined = { viewModel.setUseContacts(false) }
                )
            }
            contactsRationalShowed = true
        }
    }

    LaunchedEffect(Unit) {
        if (destination == "fns_login_key") {
            delay(200.milliseconds)
            scrollState.animateScrollTo(fnsLoginItemPosition.toInt())
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        PreserveDecimalsComponent(
            value = preserveDecimals,
            onChange = viewModel::setPreserveDecimals
        )

        PrefsDivider()

        SettingsGroup(name = stringResource(Res.string.prefs_trn_view_category)) {
            ShowTimeComponent(
                value = showTime,
                onChange = viewModel::setShowTime
            )

            DateFormatComponent(
                value = dateFormat,
                onChange = viewModel::setDateFormat
            )

            TransactionTemplateFieldsComponent(
                value = transactionTemplateFields,
                onChange = viewModel::setTransactionTemplateFields
            )

            GroupTransactionsComponent(
                value = groupTransactions,
                onChange = viewModel::setGroupTransactions
            )
        }

        PrefsDivider()

        SettingsGroup(name = stringResource(Res.string.prefs_trn_editing_category)) {
            AutoFillTransactionComponent(
                value = transactionAutoFill,
                onChange = viewModel::setTransactionAutoFill
            )

            AutoFillingFieldsComponent(
                enabled = transactionAutoFill,
                value = autoFillingFields,
                onSave = viewModel::setAutoFillingFields
            )

            AutoCorrectAmountComponent(
                value = autoCorrectAmount,
                onChange = viewModel::setAutoCorrectAmount
            )

            UseLocationByDefaultComponent(
                value = useLocationByDefault,
                onChange = {
                    if (it) {
                        if (permissionsController.hasLocationPermission()) {
                            viewModel.setUseLocationByDefault(true)
                        } else {
                            showOpenLocationPermissionsSettingsDialog = true
                        }
                    } else {
                        viewModel.setUseLocationByDefault(false)
                    }
                }
            )

            SettingsGroup(name = stringResource(Res.string.search)) {

                ActivateReceiverSearchComponent(
                    value = activateReceiverSearch,
                    onChange = viewModel::setActivateReceiverSearch
                )

                ActivateCategorySearchComponent(
                    value = activateCategorySearch,
                    onChange = viewModel::setActivateCategorySearch
                )

                ActivateProjectSearchComponent(
                    value = activateProjectSearch,
                    onChange = viewModel::setActivateProjectSearch
                )
            }

            UseContactsComponent(
                value = useContacts,
                onChange = {
                    if (it) {
                        if (permissionsController.hasContactsPermission()) {
                            viewModel.setUseContacts(true)
                        } else {
                            showOpenContactsPermissionsSettingsDialog = true
                        }
                    } else {
                        viewModel.setUseContacts(false)
                    }
                }
            )

            AutoGenerateTransactionNumberComponent(
                value = generateTransactionNumber,
                onChange = viewModel::setGenerateTransactionNumber
            )
        }

        if (viewModel.hasQrScanFeature) {
            PrefsDivider()

            SettingsGroup(name = stringResource(Res.string.prefs_trn_scan_receipt_category)) {
                ShowQrScanIconComponent(
                    value = showQrScanIcon,
                    onChange = {
                        viewModel.setShowQrScanIcon(it)
                        if (viewModel.hasQrScanFeature) {
                            if (it) {
                                viewModel.installQrCodeScanShortcut()
                            } else {
                                viewModel.removeQrCodeScanShortcut()
                            }
                        }
                    }
                )

                FillSplitsFromReceiptComponent(
                    value = fillSplitsFromReceipt,
                    onChange = viewModel::setFillSplitsFromReceipt
                )

                val coroutineScope = rememberCoroutineScope()
                var fnsMessage by remember { mutableStateOf("") }
                if (fnsMessage.isNotBlank()) {
                    AlertDialog(
                        title = { Text("ЛК ФНС") },
                        text = { Text(fnsMessage) },
                        confirmButton = {
                            TextButton(onClick = { fnsMessage = "" }) {
                                Text(stringResource(Res.string.dialog_ok))
                            }
                        },
                        onDismissRequest = { fnsMessage = "" }
                    )
                }

                Spacer(modifier = Modifier.then(Modifier.onGloballyPositioned {
                    fnsLoginItemPosition = it.positionInRoot().y
                }))
                val factory = koinInject<ReceiptInfoServiceFactory>()
                SignInToFnsComponent(
                    signedIn = fnsSignedIn,
                    enabled = fillSplitsFromReceipt,
                    login = fnsLogin,
                    password = fnsPassword,
                    onSave = { l, p ->
                        coroutineScope.launch {
                            val loginResult = factory.create().login(l ?: "", p ?: "")
                            if (loginResult is NetworkResult.Error) {
                                val messageBuilder = StringBuilder(100)
                                    .appendLine("Ошибка входа в сервис")
                                    .append(loginResult.getMessage())
                                fnsMessage = messageBuilder.toString()
                            } else {
                                viewModel.setFnsLogin(l)
                                viewModel.setFnsPassword(p)
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun PreserveDecimalsComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_trn_preserve_decimals),
        description = stringResource(Res.string.prefs_trn_preserve_decimals_summary),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun ShowTimeComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_trn_view_show_time),
        description = stringResource(Res.string.prefs_trn_view_show_time_description),
        state = value,
        iconResId = Res.drawable.baseline_access_time_24,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun DateFormatComponent(
    value: State<String>,
    onChange: (String) -> Unit
) {
    val values = stringArrayResource(Res.array.prefs_trn_view_date_format_values)
    val names = stringArrayResource(Res.array.prefs_trn_view_date_format_titles)

    SettingsSelector(
        name = stringResource(Res.string.prefs_trn_view_date_format),
        description = names[values.indexOf(value.value).coerceAtLeast(0)],
        state = value,
        icon = { Icon(painterResource(Res.drawable.baseline_date_range_24), null) },
        items = values
            .mapIndexed { index, s -> Pair(s, names[index]) }
            .associate { it }
            .toImmutableMap(),
        onSave = onChange
    )
}

@Composable
fun AutoFillTransactionComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_trn_auto_fill_transaction),
        description = stringResource(Res.string.prefs_trn_auto_fill_transaction_summary),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun AutoFillingFieldsComponent(
    enabled: State<Boolean>,
    value: State<String?>,
    onSave: (String?) -> Unit
) {
    var openDialog by remember { mutableStateOf(false) }

    if (openDialog) {
        val helper = AutoFillingFieldsHelper(value.value)
        val allChecked = remember { mutableStateOf(helper.allFields()) }
        val accountChecked = remember { mutableStateOf(helper.account()) }
        val amountChecked = remember { mutableStateOf(helper.amount()) }
        val categoryChecked = remember { mutableStateOf(helper.category()) }
        val projectChecked = remember { mutableStateOf(helper.project()) }
        val contactChecked = remember { mutableStateOf(helper.contact()) }
        val memoChecked = remember { mutableStateOf(helper.memo()) }
        val splitsChecked = remember { mutableStateOf(helper.splits()) }
        val tagsChecked = remember { mutableStateOf(helper.tags()) }

        AlertDialog(
            onDismissRequest = { openDialog = false },
            title = { Text(text = stringResource(Res.string.prefs_trn_auto_fill_fields)) },
            text = {
                AutoFillingFieldsDialog(
                    allChecked = allChecked,
                    accountChecked = accountChecked,
                    amountChecked = amountChecked,
                    categoryChecked = categoryChecked,
                    projectChecked = projectChecked,
                    contactChecked = contactChecked,
                    memoChecked = memoChecked,
                    splitsChecked = splitsChecked,
                    tagsChecked = tagsChecked,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    openDialog = false
                    helper.setAllFields(allChecked.value)
                    helper.setAccount(accountChecked.value)
                    helper.setAmount(amountChecked.value)
                    helper.setCategory(categoryChecked.value)
                    helper.setProject(projectChecked.value)
                    helper.setContact(contactChecked.value)
                    helper.setMemo(memoChecked.value)
                    helper.setSplits(splitsChecked.value)
                    helper.setTags(tagsChecked.value)
                    onSave(helper.state)
                }) {
                    Text(text = stringResource(Res.string.dialog_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { openDialog = false }) {
                    Text(text = stringResource(Res.string.dialog_cancel))
                }
            }
        )
    }

    SettingsClickable(
        name = stringResource(Res.string.prefs_trn_auto_fill_fields),
        enabled = enabled.value,
        onClick = { openDialog = true }
    )
}

@Composable
fun AutoCorrectAmountComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_trn_auto_correct_amount),
        description = stringResource(Res.string.prefs_trn_auto_correct_amount_description),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun UseLocationByDefaultComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_trn_default_location_usage),
        state = value,
        iconResId = Res.drawable.baseline_location_on_24,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun ActivateReceiverSearchComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_trn_activate_receiver_search),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun ActivateCategorySearchComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_trn_activate_category_search),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun ActivateProjectSearchComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_trn_activate_project_search),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun UseContactsComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_trn_use_contacts),
        state = value,
        iconResId = Res.drawable.baseline_contacts_24,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun AutoGenerateTransactionNumberComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_trn_autogenerate_number),
        description = stringResource(Res.string.prefs_trn_autogenerate_number_summary),
        iconResId = Res.drawable.baseline_numbers_24,
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun ShowQrScanIconComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_trn_show_scan_icon),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun FillSplitsFromReceiptComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_trn_fill_in_split),
        description = stringResource(Res.string.prefs_trn_fill_in_split_description),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun SignInToFnsComponent(
    signedIn: State<Boolean>,
    enabled: State<Boolean>,
    login: State<String?>,
    password: State<String?>,
    onSave: (login: String?, password: String?) -> Unit
) {
    var openDialog by remember { mutableStateOf(false) }

    if (openDialog) {
        val loginText = remember { mutableStateOf(login.value) }
        val passwordText = remember { mutableStateOf(password.value) }

        AlertDialog(
            onDismissRequest = { openDialog = false },
            title = { Text(stringResource(Res.string.prefs_trn_scan_receipt_fns_login)) },
            text = { FnsLoginDialog(loginText, passwordText) },
            confirmButton = {
                TextButton(onClick = {
                    openDialog = false
                    onSave(loginText.value, passwordText.value)
                }) {
                    Text(text = stringResource(Res.string.dialog_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { openDialog = false }) {
                    Text(text = stringResource(Res.string.dialog_cancel))
                }
            }
        )
    }

    SettingsClickable(
        name = stringResource(Res.string.prefs_trn_scan_receipt_fns_login),
        description = if (!signedIn.value)
            stringResource(Res.string.prefs_trn_scan_receipt_fns_login_description)
        else
            ":)",
        enabled = enabled.value,
        onClick = { openDialog = true }
    )
}

@Composable
private fun AutoFillingFieldsDialog(
    allChecked: MutableState<Boolean>,
    accountChecked: MutableState<Boolean>,
    amountChecked: MutableState<Boolean>,
    categoryChecked: MutableState<Boolean>,
    projectChecked: MutableState<Boolean>,
    contactChecked: MutableState<Boolean>,
    memoChecked: MutableState<Boolean>,
    splitsChecked: MutableState<Boolean>,
    tagsChecked: MutableState<Boolean>,
) {
    Column {
        CheckboxRow(
            name = stringResource(Res.string.prefs_trn_auto_fill_all_fields),
            checked = allChecked.value,
            onCheckedChange = { allChecked.value = !allChecked.value }
        )
        CheckboxRow(
            name = stringResource(Res.string.AccountText),
            checked = accountChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { accountChecked.value = !accountChecked.value }
        )
        CheckboxRow(
            name = stringResource(Res.string.AmountText),
            checked = amountChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { amountChecked.value = !amountChecked.value }
        )
        CheckboxRow(
            name = stringResource(Res.string.CategoryText),
            checked = categoryChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { categoryChecked.value = !categoryChecked.value }
        )
        CheckboxRow(
            name = stringResource(Res.string.ProjectText),
            checked = projectChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { projectChecked.value = !projectChecked.value }
        )
        CheckboxRow(
            name = stringResource(Res.string.ContactText),
            checked = contactChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { contactChecked.value = !contactChecked.value }
        )
        CheckboxRow(
            name = stringResource(Res.string.MemoText),
            checked = memoChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { memoChecked.value = !memoChecked.value }
        )
        CheckboxRow(
            name = stringResource(Res.string.splits_text),
            checked = splitsChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { splitsChecked.value = !splitsChecked.value }
        )
        CheckboxRow(
            name = stringResource(Res.string.catalogs_tags),
            checked = tagsChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { tagsChecked.value = !tagsChecked.value }
        )
    }
}

@Composable
private fun FnsLoginDialog(login: MutableState<String?>, password: MutableState<String?>) {
    Column {
        TextField(
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(Res.string.prefs_trn_scan_receipt_login)) },
            value = login.value ?: "",
            onValueChange = { login.value = it.ifBlank { null } }
        )
        TextField(
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(Res.string.prefs_trn_scan_receipt_password)) },
            value = password.value ?: "",
            onValueChange = { password.value = it.ifBlank { null } },
            keyboardOptions = KeyboardOptions.Default.copy(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false
            ),
            visualTransformation = PasswordVisualTransformation()
        )
    }
}

@Preview
@Composable
private fun PreviewPreserveDecimalsComponent() {
    AppTheme {
        PreserveDecimalsComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewShowTimeComponent() {
    AppTheme {
        ShowTimeComponent(
            value = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewDateFormatComponent() {
    AppTheme {
        DateFormatComponent(
            value = remember { mutableStateOf("d/M") },
            onChange = {}
        )
    }
}

@Preview
@Composable
fun PreviewAutoFillTransactionComponent() {
    AppTheme {
        AutoFillTransactionComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
fun PreviewAutoFillingFieldsComponent() {
    AppTheme {
        AutoFillingFieldsComponent(
            enabled = remember { mutableStateOf(true) },
            value = remember { mutableStateOf("") },
            onSave = {}
        )
    }
}

@Preview
@Composable
private fun PreviewAutoFillingFieldsDialog() {
    AppTheme {
        AutoFillingFieldsDialog(
            remember { mutableStateOf(false) },
            remember { mutableStateOf(false) },
            remember { mutableStateOf(false) },
            remember { mutableStateOf(false) },
            remember { mutableStateOf(false) },
            remember { mutableStateOf(true) },
            remember { mutableStateOf(false) },
            remember { mutableStateOf(true) },
            remember { mutableStateOf(true) },
        )
    }
}

@Preview
@Composable
private fun PreviewAutoFillingFieldsDialogAllFields() {
    AppTheme {
        AutoFillingFieldsDialog(
            remember { mutableStateOf(true) },
            remember { mutableStateOf(false) },
            remember { mutableStateOf(false) },
            remember { mutableStateOf(false) },
            remember { mutableStateOf(false) },
            remember { mutableStateOf(true) },
            remember { mutableStateOf(false) },
            remember { mutableStateOf(true) },
            remember { mutableStateOf(true) },
        )
    }
}

@Preview
@Composable
fun PreviewAutoCorrectAmountComponent() {
    AppTheme {
        AutoCorrectAmountComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
fun PreviewUseLocationByDefaultComponent() {
    AppTheme {
        UseLocationByDefaultComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
fun PreviewActivateReceiverSearchComponent() {
    AppTheme {
        ActivateReceiverSearchComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
fun PreviewActivateCategorySearchComponent() {
    AppTheme {
        ActivateCategorySearchComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
fun PreviewActivateProjectSearchComponent() {
    AppTheme {
        ActivateProjectSearchComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
fun PreviewUseContactsComponent() {
    AppTheme {
        UseContactsComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
fun PreviewAutoGenerateTransactionNumberComponent() {
    AppTheme {
        AutoGenerateTransactionNumberComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
fun PreviewShowQrScanIconComponent() {
    AppTheme {
        ShowQrScanIconComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
fun PreviewFillSplitsFromReceiptComponent() {
    AppTheme {
        FillSplitsFromReceiptComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
fun PreviewSignInToFnsComponent() {
    AppTheme {
        SignInToFnsComponent(
            signedIn = remember { mutableStateOf(false) },
            enabled = remember { mutableStateOf(false) },
            login = remember { mutableStateOf("") },
            password = remember { mutableStateOf("") },
            onSave = { _, _ -> }
        )
    }
}

@Preview
@Composable
private fun PreviewFnsLoginDialog() {
    AppTheme {
        FnsLoginDialog(
            remember { mutableStateOf("my-name") },
            remember { mutableStateOf("my-pass") }
        )
    }
}
