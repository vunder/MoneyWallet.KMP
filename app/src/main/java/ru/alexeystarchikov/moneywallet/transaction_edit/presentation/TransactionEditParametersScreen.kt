package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import android.Manifest
import android.content.Context
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.helpers.isPermissionGranted
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1
import java.util.UUID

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
                emptyList()
        )
    }
    val requestContactsLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) {
            if (!it)
                return@rememberLauncherForActivityResult
            systemContacts = getContacts(localContext).toImmutableList()
        }

    TransactionEditParametersContent(
        modifier = modifier,
        date = date,
        onDateClick = {},
        onTimeClick = {},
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
        allTags = persistentListOf(),
        onAddTag = viewModel::addTag,
        onRemoveTag = viewModel::removeTag,
        contactSuggestions = persistentListOf(),
        onGetContactSuggestions = { requestContactsLauncher.launch(Manifest.permission.READ_CONTACTS) }
    )
}

private fun getContacts(context: Context): List<String> =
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
            contacts.distinct()
        }
