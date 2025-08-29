package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_no
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.dialog_yes
import moneywallet.composeapp.generated.resources.splits_reset_ask
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.helpers.fromEpochMilliseconds
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ContactsPermissionRationaleDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.LocationPermissionRationaleDialog
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ScheduledTransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditParametersScreen(
    modifier: Modifier = Modifier,
    viewModel: TransactionEditViewModel,
    onAmountChangeRequest: () -> Unit,
    onCategoryChangeRequest: () -> Unit,
    onReceiverChangeRequest: () -> Unit,
    onAccountSelectRequest: () -> Unit,
    onProjectSelectRequest: () -> Unit
) {
    val isRecurring = remember { viewModel is ScheduledTransactionEditViewModel }
    val date = viewModel.date.collectAsState()
    val account by viewModel.account.collectAsState()
    val amountText = viewModel.amountText.collectAsState()
    val category = viewModel.category.collectAsState()
    val receiver = viewModel.receiverName.collectAsState()
    val project = viewModel.project.collectAsState()
    val confirmed = viewModel.confirmed.collectAsState()
    val canChangeUseLocation = viewModel.canChangeUseLocation.collectAsState()
    val useLocation = viewModel.useLocation.collectAsState(initial = false)
    val memo = viewModel.memoText.collectAsState()
    val contacts = viewModel.systemContacts.collectAsState()
    val contact = viewModel.contactText.collectAsState()
    val number = viewModel.numberText.collectAsState()
    val tags by viewModel.tags.collectAsState(initial = persistentListOf())
    val allTags by viewModel.allTags.collectAsState(initial = persistentListOf())
    val fieldsOrder = viewModel.fieldsOrder.collectAsState()

    val permissionsController = koinInject<PermissionsController>()

    LaunchedEffect(LocalLifecycleOwner.current.lifecycle) {
        viewModel.setCanTrackLocation(permissionsController.hasLocationPermission())
    }

    var askedForLocation by rememberSaveable { mutableStateOf(false) }
    var showLocationRationalDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        viewModel.useLocationByDefault.collect { useLocationByDefault ->
            if (useLocationByDefault) {
                if (permissionsController.isLocationPermissionAlwaysDenied()) {
                    viewModel.setCanTrackLocation(false)
                    askedForLocation = true
                } else if (!permissionsController.hasLocationPermission() && !askedForLocation) {
                    askedForLocation = true
                    if (permissionsController.shouldShowLocationRationalDialog()) {
                        showLocationRationalDialog = true
                    } else {
                        permissionsController.requestLocationPermission(
                            granted = { viewModel.setCanTrackLocation(true) },
                            declined = { viewModel.setCanTrackLocation(false) }
                        )
                    }
                } else if (permissionsController.hasLocationPermission())
                    viewModel.setCanTrackLocation(true)
            }
        }
    }
    if (showLocationRationalDialog) {
        LocationPermissionRationaleDialog(
            onDismiss = { showLocationRationalDialog = false },
            onRequest = {
                showLocationRationalDialog = false
                permissionsController.requestLocationPermission(
                    granted = { viewModel.setCanTrackLocation(true) },
                    declined = { viewModel.setCanTrackLocation(false) }
                )
            },
            onDeny = { showLocationRationalDialog = false }
        )
    }

    LaunchedEffect(LocalLifecycleOwner.current.lifecycle) {
        viewModel.setCanReadContacts(permissionsController.hasContactsPermission())
    }
    var askedForContacts by rememberSaveable { mutableStateOf(false) }
    var showContactsRationalDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(askedForContacts) {
        if (viewModel.useContacts.first() && askedForContacts && !permissionsController.hasContactsPermission()) {
            permissionsController.requestContactsPermission(
                granted = { viewModel.setCanReadContacts(true) },
                declined = { showRational ->
                    viewModel.setCanReadContacts(false)
                    showContactsRationalDialog = showRational
                }
            )
        }
    }
    if (showContactsRationalDialog) {
        ContactsPermissionRationaleDialog(
            onDismiss = { showContactsRationalDialog = false },
            onRequest = {
                showContactsRationalDialog = false
                permissionsController.requestContactsPermission(
                    granted = { viewModel.setCanReadContacts(true) },
                    declined = { viewModel.setCanReadContacts(false) }
                )
            },
            onDeny = { showContactsRationalDialog = false }
        )
    }

    var requestDate by remember { mutableStateOf(false) }
    if (requestDate) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = date.value.value.toInstant(TimeZone.currentSystemDefault())
                .toEpochMilliseconds()
        )
        DatePickerDialog(
            onDismissRequest = { requestDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        requestDate = false
                        viewModel.setDate(
                            LocalDate.fromEpochMilliseconds(dateState.selectedDateMillis ?: 0)
                        )
                    },
                    enabled = dateState.selectedDateMillis != null
                ) {
                    Text(stringResource(Res.string.dialog_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { requestDate = false }) {
                    Text(stringResource(Res.string.dialog_cancel))
                }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    var requestTime by remember { mutableStateOf(false) }
    if (requestTime) {
        val calendar = date.value.value
        val timeState = rememberTimePickerState(
            initialHour = calendar.hour,
            initialMinute = calendar.minute,
        )
        AlertDialog(
//            title = {},
            text = { TimePicker(state = timeState) },
            onDismissRequest = { requestTime = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        requestTime = false
                        viewModel.setTime(LocalTime(timeState.hour, timeState.minute))
                    }
                ) {
                    Text(stringResource(Res.string.dialog_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { requestTime = false }) {
                    Text(stringResource(Res.string.dialog_cancel))
                }
            }
        )
    }

    var actionToClearSplits by remember { mutableStateOf<(() -> Unit)?>(null) }
    if (actionToClearSplits != null) {
        AlertDialog(
            text = { Text(stringResource(Res.string.splits_reset_ask)) },
            onDismissRequest = { actionToClearSplits = null },
            confirmButton = {
                TextButton(onClick = {
                    actionToClearSplits?.invoke()
                    actionToClearSplits = null
                }) {
                    Text(stringResource(Res.string.dialog_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { actionToClearSplits = null }) {
                    Text(stringResource(Res.string.dialog_no))
                }
            }
        )
    }

    TransactionEditParametersContent(
        modifier = modifier.padding(16.dp),
        fieldsOrderState = fieldsOrder,
        isRecurring = isRecurring,
        date = date,
        onDateClick = { requestDate = true },
        onTimeClick = { requestTime = true },
        amountText = amountText,
        onAmountChangeRequest = onAmountChangeRequest,
        category = category,
        onCategoryChangeRequest = {
            if (viewModel.hasSplits)
                actionToClearSplits = onCategoryChangeRequest
            else
                onCategoryChangeRequest()
        },
        onCategoryClear = {
            if (viewModel.hasSplits)
                actionToClearSplits = viewModel::clearCategory
            else
                viewModel.clearCategory()
        },
        receiver = receiver,
        onReceiverChangeRequest = onReceiverChangeRequest,
        onReceiverClear = { viewModel.setReceiverId(null) },
        accountNameText = account.name,
        accountBalanceText = account.balance.text,
        onAccountChangeRequest = onAccountSelectRequest,
        confirmedValue = confirmed,
        onConfirmedChange = viewModel::setConfirmed,
        canChangeUseLocation = canChangeUseLocation,
        useLocation = useLocation,
        onUseLocationChange = viewModel::setUseLocation,
        memoText = memo,
        onMemoChange = viewModel::setMemo,
        project = project,
        onProjectChangeRequest = {
            if (viewModel.hasSplits)
                actionToClearSplits = onProjectSelectRequest
            else
                onProjectSelectRequest()
        },
        onProjectClear = {
            if (viewModel.hasSplits)
                actionToClearSplits = { viewModel.projectId = null }
            else
                viewModel.projectId = null
        },
        numberText = number,
        onNumberChange = viewModel::setNumber,
        onGenerateNumber = viewModel::generateNumber,
        contactText = contact,
        onContactChange = viewModel::setContact,
        tags = tags,
        allTags = allTags,
        onAddTag = viewModel::addTag,
        onRemoveTag = viewModel::removeTag,
        contactSuggestions = contacts,
        onGetContactSuggestions = { askedForContacts = true }
    )
}
