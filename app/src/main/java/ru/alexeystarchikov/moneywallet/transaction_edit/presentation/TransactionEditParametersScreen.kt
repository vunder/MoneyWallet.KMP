package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import android.Manifest
import android.content.Context
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.isPermissionGranted
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditParametersScreen(
    modifier: Modifier = Modifier,
    viewModel: TransactionEditViewModel1,
    onCategoryChangeRequest: (UUID?) -> Unit,
    onReceiverChangeRequest: (UUID?) -> Unit,
    onAccountSelectRequest: (UUID?) -> Unit,
    onProjectSelectRequest: (UUID?) -> Unit,
    onGoBack: () -> Unit
) {
    val date by viewModel.date.collectAsState()
//    val account by viewModel.account.collectAsState(initial = null)
//    val amountText by viewModel.amountText.collectAsState(initial = "?")
//    val categoryText by viewModel.categoryText.collectAsState(initial = null)
//    val receiverText by viewModel.receiverText.collectAsState(initial = null)
//    val projectText by viewModel.projectText.collectAsState(initial = null)
//    val confirmation = remember { mutableStateOf(viewModel.isConfirmed) }
//    val memoText = remember { mutableStateOf(viewModel.memoText) }
    val tags by viewModel.tags.collectAsState(initial = persistentListOf())
    val allTags by viewModel.allTags.collectAsState(initial = persistentListOf())

//    var amountDialog by remember { mutableStateOf(false) }
//    if (amountDialog) {
//        val amountViewModel = hiltViewModel<AmountViewModel>()
//        amountViewModel.setup(
//            viewModel.amount,
//            account?.currency?.id ?: emptyGuid(),
//            viewModel.amount <= BigDecimal.ZERO,
//            NegativeSignUsage.DontCare
//        )
//        BasicAlertDialog(onDismissRequest = { amountDialog = false }) {
//            AmountSelectDialogContent(
//                viewModel = amountViewModel,
//                onDismiss = { amountDialog = false },
//                onAmountSelected = {
//                    viewModel.setAmount(amountViewModel.currentNumber)
//                    amountDialog = false
//                })
//        }
//    }

    val localContext = LocalContext.current
    var systemContacts by remember {
        mutableStateOf(
            if (localContext.isPermissionGranted(Manifest.permission.READ_CONTACTS))
                getContacts(localContext)
            else
                persistentListOf()
        )
    }
    val requestContactsLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) {
            if (!it)
                return@rememberLauncherForActivityResult
            systemContacts = getContacts(localContext)
        }

    var requestDate by remember { mutableStateOf(false) }
    if (requestDate) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = date.value.time)
        DatePickerDialog(
            onDismissRequest = { requestDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        requestDate = false
                        viewModel.setDate(
                            Date(dateState.selectedDateMillis ?: 0).toInstant()
                                .atZone(ZoneId.systemDefault()).toLocalDate()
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
        val timeState = rememberTimePickerState(
            initialHour = date.value.hours,
            initialMinute = date.value.minutes,
        )
        AlertDialog(
//            title = {},
            text = { TimePicker(state = timeState) },
            onDismissRequest = { requestTime = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        requestTime = false
                        viewModel.setTime(LocalTime.of(timeState.hour, timeState.minute))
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

    TransactionEditParametersContent(
        modifier = modifier,
        date = date,
        onDateClick = { requestDate = true },
        onTimeClick = { requestTime = true },
        amountText = "",
        onAmountChangeRequest = {
//            amountDialog = true
        },
        categoryText = "",
        onCategoryChangeRequest = {
//            onCategoryChangeRequest(viewModel.getCategoryId())
        },
        onCategoryClear = {
//            viewModel.setCategoryId(null)
        },
        receiverText = "",
        onReceiverChangeRequest = {
//            onReceiverChangeRequest(viewModel.getReceiverId())
        },
        onReceiverClear = {
//            viewModel.setReceiverId(null)
        },
        accountNameText = "",//account?.account?.name ?: "",
        accountBalanceText = "",
//        account?.currency?.amountToText(
//            account?.account?.balance ?: BigDecimal.ZERO
//        ) ?: "",
        onAccountChangeRequest = {
//            onAccountSelectRequest(viewModel.getAccountId())
        },
        confirmedValue = remember { mutableStateOf(false) },
        memoText = remember {
            mutableStateOf("")
        },
        projectText = "",
        onProjectChangeRequest = {
//            onProjectSelectRequest(viewModel.getProjectId())
        },
        onProjectClear = {
//            viewModel.setProjectId(null)
        },
        contactText = viewModel.contactText,
        onContactChange = { viewModel.contactText = it },
        tags = tags,
        allTags = allTags,
        onAddTag = viewModel::addTag,
        onRemoveTag = viewModel::removeTag,
        contactSuggestions = systemContacts,
        onGetContactSuggestions = { requestContactsLauncher.launch(Manifest.permission.READ_CONTACTS) }
    )
}

private fun getContacts(context: Context): ImmutableList<String> =
    context.contentResolver.query(ContactsContract.Contacts.CONTENT_URI, null, null, null, null)
        .use { cursor ->
            val contacts = ArrayList<String>()
            val colIndex =
                cursor?.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME) ?: -1
            if ((cursor?.count ?: 0) > 0 && colIndex >= 0) {
                while (cursor!!.moveToNext()) {
                    cursor.getString(colIndex)?.let { name ->
                        contacts.add(name)
                    }
                }
            }
            contacts.distinct().toImmutableList()
        }
