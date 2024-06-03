package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import android.Manifest
import android.content.Context
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isPermissionGranted
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutEditViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ContactsPermissionRationaleDialog
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import java.math.BigDecimal
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun ShortcutEditPreferencesScreen(
    viewModel: ShortcutEditViewModel,
    onCategoryChangeRequest: (UUID?) -> Unit,
    onReceiverChangeRequest: (UUID?) -> Unit,
    onAccountSelectRequest: (UUID?) -> Unit,
    onProjectSelectRequest: (UUID?) -> Unit,
    onGoBack: () -> Unit
) {
    val shortText = remember { mutableStateOf(viewModel.shortText) }
    val longText = remember { mutableStateOf(viewModel.longText) }
    val account by viewModel.account.collectAsState(initial = null)
    val amountText by viewModel.amountText.collectAsState(initial = "?")
    val categoryText by viewModel.categoryText.collectAsState(initial = null)
    val receiverText by viewModel.receiverText.collectAsState(initial = null)
    val projectText by viewModel.projectText.collectAsState(initial = null)
    val confirmation = remember { mutableStateOf(viewModel.isConfirmed) }
    val memoText = remember { mutableStateOf(viewModel.memoText) }
    val contactText = remember { mutableStateOf(viewModel.contactText) }
    val tags by viewModel.tags.collectAsState()
    val allTags by viewModel.allTags.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    Scaffold(floatingActionButton = {
        FloatingActionButton(onClick = {
            if (shortText.value.isEmpty() || longText.value.isEmpty())
                return@FloatingActionButton

            coroutineScope.launch {
                viewModel.saveShortcut(
                    shortText.value,
                    longText.value,
                    memoText.value,
                    contactText.value
                )
                onGoBack()
            }
        }) {
            Icon(Icons.Default.Save, null)
        }
    }) { padding ->
        var amountDialog by remember { mutableStateOf(false) }
        if (amountDialog) {
            val amountViewModel = hiltViewModel<AmountViewModel>()
            amountViewModel.setup(
                viewModel.amount,
                account?.currency?.id ?: emptyGuid(),
                viewModel.amount <= BigDecimal.ZERO,
                NegativeSignUsage.DontCare
            )
            BasicAlertDialog(onDismissRequest = { amountDialog = false }) {
                AmountSelectDialogContent(
                    viewModel = amountViewModel,
                    onDismiss = { amountDialog = false },
                    onAmountSelected = {
                        viewModel.setAmount(amountViewModel.currentNumber)
                        amountDialog = false
                    })
            }
        }

        var askedForContacts by rememberSaveable { mutableStateOf(false) }
        val contactsPermission = rememberPermissionState(permission = Manifest.permission.READ_CONTACTS)
        var showContactsRationalDialog by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(key1 = askedForContacts) {
            if (viewModel.useContacts && askedForContacts && !contactsPermission.status.isGranted && contactsPermission.status.shouldShowRationale)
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

        val localContext = LocalContext.current
        val systemContacts by remember(contactsPermission.status) {
            mutableStateOf(
                if (contactsPermission.status.isGranted)
                    getContacts(localContext)
                else
                    persistentListOf()
            )
        }

        ShortcutEditPreferencesContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            shortTitleText = shortText,
            longTitleText = longText,
            amountText = amountText,
            onAmountChangeRequest = {
                amountDialog = true
            },
            categoryText = categoryText,
            onCategoryChangeRequest = { onCategoryChangeRequest(viewModel.getCategoryId()) },
            onCategoryClear = { viewModel.setCategoryId(null) },
            receiverText = receiverText,
            onReceiverChangeRequest = { onReceiverChangeRequest(viewModel.getReceiverId()) },
            onReceiverClear = { viewModel.setReceiverId(null) },
            accountNameText = account?.account?.name ?: "",
            accountBalanceText = account?.currency?.amountToText(
                account?.account?.balance ?: BigDecimal.ZERO
            ) ?: "",
            onAccountChangeRequest = { onAccountSelectRequest(viewModel.getAccountId()) },
            confirmedValue = confirmation,
            memoText = memoText,
            projectText = projectText,
            onProjectChangeRequest = { onProjectSelectRequest(viewModel.getProjectId()) },
            onProjectClear = { viewModel.setProjectId(null) },
            contactText = contactText,
            tags = tags,
            allTags = allTags,
            onAddTag = viewModel::addTag,
            onRemoveTag = viewModel::removeTag,
            contactSuggestions = systemContacts.toImmutableList(),
            onGetContactSuggestions = { askedForContacts = true }
        )
    }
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
