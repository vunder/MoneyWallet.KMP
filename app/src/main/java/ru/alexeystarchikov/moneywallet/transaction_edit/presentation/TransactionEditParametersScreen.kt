package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import android.Manifest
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ContactsPermissionRationaleDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.LocationPermissionRationaleDialog
import ru.alexeystarchikov.moneywallet.transaction_edit.application.ScheduledTransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class,
    ExperimentalUuidApi::class
)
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

    var showLocationRationalDialog by rememberSaveable { mutableStateOf(false) }
    val locationPermission = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ),
        onPermissionsResult = { viewModel.setCanTrackLocation(it.values.contains(true)) }
    )
    LaunchedEffect(Unit) {
        viewModel.useLocationByDefault.collect { useLocationByDefault ->
            if (useLocationByDefault) {
                if (locationPermission.permissions.all { !it.status.isGranted } && locationPermission.shouldShowRationale) {
                    showLocationRationalDialog = true
                } else if (locationPermission.permissions.any { it.status.isGranted })
                    viewModel.setCanTrackLocation(true)
            }
        }
    }
    if (showLocationRationalDialog) {
        LocationPermissionRationaleDialog(
            onDismiss = { showLocationRationalDialog = false },
            onRequest = {
                showLocationRationalDialog = false
                locationPermission.launchMultiplePermissionRequest()
            },
            onDeny = { showLocationRationalDialog = false }
        )
    }

    var askedForContacts by rememberSaveable { mutableStateOf(false) }
    val contactsPermission = rememberPermissionState(permission = Manifest.permission.READ_CONTACTS)
    var showContactsRationalDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(contactsPermission) {
        viewModel.setCanReadContacts(contactsPermission.status.isGranted)
    }
    LaunchedEffect(key1 = askedForContacts) {
        if (viewModel.useContacts.first() && askedForContacts && !contactsPermission.status.isGranted && contactsPermission.status.shouldShowRationale)
            showContactsRationalDialog = true
    }
    if (showContactsRationalDialog) {
        ContactsPermissionRationaleDialog(
            onDismiss = { showContactsRationalDialog = false },
            onRequest = {
                showContactsRationalDialog = false
                contactsPermission.launchPermissionRequest()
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
                            Instant.fromEpochMilliseconds(dateState.selectedDateMillis ?: 0)
                                .toLocalDateTime(TimeZone.currentSystemDefault())
                                .date
                        )
                    },
                    enabled = dateState.selectedDateMillis != null
                ) {
                    Text(stringResource(id = R.string.dialog_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { requestDate = false }) {
                    Text(stringResource(id = R.string.dialog_cancel))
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
                    Text(stringResource(id = R.string.dialog_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { requestTime = false }) {
                    Text(stringResource(id = R.string.dialog_cancel))
                }
            }
        )
    }

    var actionToClearSplits by remember { mutableStateOf<(() -> Unit)?>(null) }
    if (actionToClearSplits != null) {
        AlertDialog(
            text = { Text(stringResource(id = R.string.splits_reset_ask)) },
            onDismissRequest = { actionToClearSplits = null },
            confirmButton = {
                TextButton(onClick = {
                    actionToClearSplits?.invoke()
                    actionToClearSplits = null
                }) {
                    Text(stringResource(id = R.string.dialog_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { actionToClearSplits = null }) {
                    Text(stringResource(id = R.string.dialog_no))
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
        onReceiverClear = { viewModel.receiverId = null },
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
