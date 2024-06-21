package ru.alexeystarchikov.moneywallet.preferences.transactions.presentation

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.AutoFillingFieldsHelper
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSelector
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.ShortcutsHelper
import ru.alexeystarchikov.moneywallet.preferences.transactions.application.TransactionsPreferencesViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.services.ReceiptInfoService
import java.util.Locale

@Composable
fun TransactionsPreferencesContent(modifier: Modifier = Modifier) {
    val localContext = LocalContext.current
    val viewModel = hiltViewModel<TransactionsPreferencesViewModel>()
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

    LaunchedEffect(Unit) {
        (localContext as? Activity)?.intent?.let {
            if (it.extras?.containsKey("scrollTo") == true) {
                val destination = it.extras?.getString("scrollTo", "")
                it.removeExtra("scrollTo")
                if (destination == "fns_login_key") {
                    delay(200)
                    scrollState.animateScrollTo(fnsLoginItemPosition.toInt())
                }
            }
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

        SettingsGroup(name = stringResource(id = R.string.prefs_trn_view_category)) {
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

        SettingsGroup(name = stringResource(id = R.string.prefs_trn_editing_category)) {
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
                onChange = viewModel::setUseLocationByDefault
            )

            SettingsGroup(name = stringResource(id = R.string.search)) {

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
                onChange = viewModel::setUseContacts
            )

            AutoGenerateTransactionNumberComponent(
                value = generateTransactionNumber,
                onChange = viewModel::setGenerateTransactionNumber
            )
        }

        if (viewModel.isRussian) {
            PrefsDivider()

            SettingsGroup(name = stringResource(id = R.string.prefs_trn_scan_receipt_category)) {
                ShowQrScanIconComponent(
                    value = showQrScanIcon,
                    onChange = {
                        viewModel.setShowQrScanIcon(it)
                        if (Locale.getDefault().language.lowercase()
                                .contains("ru") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1
                        ) {
                            if (it) {
                                ShortcutsHelper.installQrCodeScanShortcut(localContext)
                            } else {
                                ShortcutsHelper.removeQrCodeScanShortcut(localContext)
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
                                Text(stringResource(id = R.string.dialog_ok))
                            }
                        },
                        onDismissRequest = { fnsMessage = "" }
                    )
                }

                Spacer(modifier = Modifier.then(Modifier.onGloballyPositioned {
                    fnsLoginItemPosition = it.positionInRoot().y
                }))
                SignInToFnsComponent(
                    signedIn = fnsSignedIn,
                    enabled = fillSplitsFromReceipt,
                    login = fnsLogin,
                    password = fnsPassword,
                    onSave = { l, p ->
                        coroutineScope.launch {
                            val loginResult = ReceiptInfoService().login(l ?: "", p ?: "")
                            withContext(Dispatchers.Main) {
                                if (loginResult is ReceiptInfoService.NetworkResult.Error) {
                                    val messageBuilder = StringBuilder(100)
                                        .appendLine("Ошибка входа в сервис")
                                        .append(loginResult.getMessage(localContext))
                                    fnsMessage = messageBuilder.toString()
                                } else {
                                    viewModel.setFnsLogin(l)
                                    viewModel.setFnsPassword(p)
                                }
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
        name = stringResource(id = R.string.prefs_trn_preserve_decimals),
        description = stringResource(id = R.string.prefs_trn_preserve_decimals_summary),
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
        name = stringResource(id = R.string.prefs_trn_view_show_time),
        description = stringResource(id = R.string.prefs_trn_view_show_time_description),
        state = value,
        icon = Icons.Default.AccessTime,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun DateFormatComponent(
    value: State<String>,
    onChange: (String) -> Unit
) {
    val values = stringArrayResource(id = R.array.prefs_trn_view_date_format_values)
    val names = stringArrayResource(id = R.array.prefs_trn_view_date_format_titles)

    SettingsSelector(
        name = stringResource(id = R.string.prefs_trn_view_date_format),
        description = names[values.indexOf(value.value).coerceAtLeast(0)],
        state = value,
        icon = { Icon(Icons.Default.DateRange, null) },
        items = values
            .mapIndexed { index, s -> Pair(s, names[index]) }
            .associate { it }
            .toPersistentMap(),
        onSave = onChange
    )
}

@Composable
fun AutoFillTransactionComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_trn_auto_fill_transaction),
        description = stringResource(id = R.string.prefs_trn_auto_fill_transaction_summary),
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

        AlertDialog(
            onDismissRequest = { openDialog = false },
            title = { Text(text = stringResource(id = R.string.prefs_trn_auto_fill_fields)) },
            text = {
                AutoFillingFieldsDialog(
                    allChecked = allChecked,
                    accountChecked = accountChecked,
                    amountChecked = amountChecked,
                    categoryChecked = categoryChecked,
                    projectChecked = projectChecked,
                    contactChecked = contactChecked,
                    memoChecked = memoChecked,
                    splitsChecked = splitsChecked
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
                    onSave(helper.state)
                }) {
                    Text(text = stringResource(id = R.string.dialog_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { openDialog = false }) {
                    Text(text = stringResource(id = R.string.dialog_cancel))
                }
            }
        )
    }

    SettingsClickable(
        name = stringResource(id = R.string.prefs_trn_auto_fill_fields),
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
        name = stringResource(id = R.string.prefs_trn_auto_correct_amount),
        description = stringResource(id = R.string.prefs_trn_auto_correct_amount_description),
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
        name = stringResource(id = R.string.prefs_trn_default_location_usage),
        state = value,
        icon = Icons.Default.LocationOn,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun ActivateReceiverSearchComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_trn_activate_receiver_search),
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
        name = stringResource(id = R.string.prefs_trn_activate_category_search),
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
        name = stringResource(id = R.string.prefs_trn_activate_project_search),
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
        name = stringResource(id = R.string.prefs_trn_use_contacts),
        state = value,
        icon = Icons.Default.Contacts,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun AutoGenerateTransactionNumberComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_trn_autogenerate_number),
        description = stringResource(id = R.string.prefs_trn_autogenerate_number_summary),
        icon = Icons.Default.Numbers,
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
        name = stringResource(id = R.string.prefs_trn_show_scan_icon),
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
        name = stringResource(id = R.string.prefs_trn_fill_in_split),
        description = stringResource(id = R.string.prefs_trn_fill_in_split_description),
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
            title = { Text(stringResource(R.string.prefs_trn_scan_receipt_fns_login)) },
            text = { FnsLoginDialog(loginText, passwordText) },
            confirmButton = {
                TextButton(onClick = {
                    openDialog = false
                    onSave(loginText.value, passwordText.value)
                }) {
                    Text(text = stringResource(id = R.string.dialog_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { openDialog = false }) {
                    Text(text = stringResource(id = R.string.dialog_cancel))
                }
            }
        )
    }

    SettingsClickable(
        name = stringResource(id = R.string.prefs_trn_scan_receipt_fns_login),
        description = if (!signedIn.value)
            stringResource(id = R.string.prefs_trn_scan_receipt_fns_login_description)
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
) {
    Column {
        CheckboxRow(
            name = stringResource(R.string.prefs_trn_auto_fill_all_fields),
            checked = allChecked.value,
            onCheckedChange = { allChecked.value = !allChecked.value }
        )
        CheckboxRow(
            name = stringResource(R.string.AccountText),
            checked = accountChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { accountChecked.value = !accountChecked.value }
        )
        CheckboxRow(
            name = stringResource(R.string.AmountText),
            checked = amountChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { amountChecked.value = !amountChecked.value }
        )
        CheckboxRow(
            name = stringResource(R.string.CategoryText),
            checked = categoryChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { categoryChecked.value = !categoryChecked.value }
        )
        CheckboxRow(
            name = stringResource(R.string.ProjectText),
            checked = projectChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { projectChecked.value = !projectChecked.value }
        )
        CheckboxRow(
            name = stringResource(R.string.ContactText),
            checked = contactChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { contactChecked.value = !contactChecked.value }
        )
        CheckboxRow(
            name = stringResource(R.string.MemoText),
            checked = memoChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { memoChecked.value = !memoChecked.value }
        )
        CheckboxRow(
            name = stringResource(R.string.splits_text),
            checked = splitsChecked.value,
            enabled = !allChecked.value,
            onCheckedChange = { splitsChecked.value = !splitsChecked.value }
        )
    }
}

@Composable
private fun FnsLoginDialog(login: MutableState<String?>, password: MutableState<String?>) {
    Column {
        TextField(
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(id = R.string.prefs_trn_scan_receipt_login)) },
            value = login.value ?: "",
            onValueChange = { login.value = it.ifBlank { null } }
        )
        TextField(
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(id = R.string.prefs_trn_scan_receipt_password)) },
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

@Composable
fun CheckboxRow(
    name: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                enabled = enabled,
                selected = checked,
                onClick = { onCheckedChange(!checked) },
                role = Role.Checkbox
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled
        )
        Text(
            modifier = Modifier.padding(start = 16.dp),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else .5f)
            ),
            text = name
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
            remember { mutableStateOf(true) }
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
