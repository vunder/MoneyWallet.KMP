package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_save_24
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutEditViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ContactsPermissionRationaleDialog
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
                if (shortText.value.isEmpty())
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
                Icon(painterResource(Res.drawable.baseline_save_24), null)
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

        val permissionsController = koinInject<PermissionsController>()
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
