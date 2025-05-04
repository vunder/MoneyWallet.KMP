package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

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
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.icerock.moko.permissions.PermissionState
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_permissions_contacts_request_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ContactsPermissionsViewModel
import ru.alexeystarchikov.moneywallet.helpers.zero
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutEditViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ContactsPermissionRationaleDialog
import ru.alexeystarchikov.moneywallet.presentation.dialogs.OpenAppPermissionSettingsDialog
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortcutEditPreferencesScreen(
    modifier: Modifier = Modifier,
    viewModel: ShortcutEditViewModel,
    onCategoryChangeRequest: (Uuid?) -> Unit,
    onReceiverChangeRequest: (Uuid?) -> Unit,
    onAccountSelectRequest: (Uuid?) -> Unit,
    onProjectSelectRequest: (Uuid?) -> Unit,
    onGoBack: () -> Unit
) {
    val shortText = remember { mutableStateOf(viewModel.shortText) }
    val longText = remember { mutableStateOf(viewModel.longText) }
    val account by viewModel.account.collectAsState(initial = null)
    val amountText = viewModel.amountText.collectAsState(initial = "?")
    val categoryText = viewModel.categoryText.collectAsState(initial = null)
    val receiverText = viewModel.receiverText.collectAsState(initial = null)
    val projectText = viewModel.projectText.collectAsState(initial = null)
    val confirmation = remember { mutableStateOf(viewModel.isConfirmed) }
    val memoText = remember { mutableStateOf(viewModel.memoText) }
    val contactText = remember { mutableStateOf(viewModel.contactText) }
    val contacts = viewModel.systemContacts.collectAsState()
    val tags by viewModel.tags.collectAsState()
    val allTags by viewModel.allTags.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    Scaffold(
        modifier = modifier,
        floatingActionButton = {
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
            val amountViewModel = koinViewModel<AmountViewModel>()
            amountViewModel.setup(
                viewModel.amount,
                account?.second?.digits ?: 2,
                viewModel.amount <= BigDecimal.ZERO
            )
            BasicAlertDialog(onDismissRequest = { amountDialog = false }) {
                AmountSelectDialogContent(
                    viewModel = amountViewModel,
                    onDismiss = { amountDialog = false },
                    onAmountSelected = {
                        viewModel.setAmount(amountViewModel.getCurrentNumber())
                        amountDialog = false
                    })
            }
        }

        var askedForContacts by rememberSaveable { mutableStateOf(false) }
        val permissionsFactory = rememberPermissionsControllerFactory()
        val permissionsController = remember(permissionsFactory) {
            permissionsFactory.createPermissionsController()
        }

        BindEffect(permissionsController)

        val permissionsViewModel = androidx.lifecycle.viewmodel.compose.viewModel {
            ContactsPermissionsViewModel(permissionsController)
        }

        viewModel.setCanReadContacts(permissionsViewModel.state == PermissionState.Granted)

        var showContactsRationalDialog by rememberSaveable { mutableStateOf(false) }
        var showOpenPermissionsSettingsDialog by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(askedForContacts) {
            if (viewModel.useContacts.first() && askedForContacts && permissionsViewModel.state != PermissionState.Granted) {
                if (permissionsViewModel.state == PermissionState.DeniedAlways) {
                    showOpenPermissionsSettingsDialog = true
                } else {
                    showContactsRationalDialog = true
                }
            }
        }

        if (showContactsRationalDialog) {
            ContactsPermissionRationaleDialog(
                onDismiss = { showContactsRationalDialog = false },
                onRequest = {
                    showContactsRationalDialog = false
                    permissionsViewModel.provideOrRequestContactsPermission()
                },
                onDeny = { showContactsRationalDialog = false }
            )
        }
        if (showOpenPermissionsSettingsDialog) {
            OpenAppPermissionSettingsDialog(
                title = stringResource(Res.string.dialog_permissions_contacts_request_title),
                onOpen = {
                    showOpenPermissionsSettingsDialog = false
                    permissionsController.openAppSettings()
                },
                onDecline = {
                    showOpenPermissionsSettingsDialog = false
                }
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
            accountNameText = account?.first?.name ?: "",
            accountBalanceText = account?.second?.amountToText(
                account?.first?.balance ?: BigDecimal.zero()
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
            contactSuggestions = contacts,
            onGetContactSuggestions = { askedForContacts = true }
        )
    }
}
