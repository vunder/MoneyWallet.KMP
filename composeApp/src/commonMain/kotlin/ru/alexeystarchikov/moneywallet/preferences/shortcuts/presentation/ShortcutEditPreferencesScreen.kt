package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_save_24
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutEditViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.EditFormMode
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.TransactionEditForm
import ru.alexeystarchikov.moneywallet.transaction_edit.presentation.rememberContactsPermissionRequest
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
    val shortText = viewModel.shortText.collectAsState()
    val longText = viewModel.longText.collectAsState()
    val fieldsOrder by viewModel.fieldsOrder.collectAsState()
    val account by viewModel.account.collectAsState(initial = null)
    val accountName by viewModel.accountName.collectAsState(initial = "")
    val accountBalance by viewModel.accountBalance.collectAsState(initial = "")
    val amountText = viewModel.amountText.collectAsState(initial = "?")
    val categoryText = viewModel.categoryText.collectAsState(initial = null)
    val receiverText = viewModel.receiverText.collectAsState(initial = null)
    val projectText = viewModel.projectText.collectAsState(initial = null)
    val confirmed = viewModel.confirmed.collectAsState()
    val memoText = viewModel.memoText.collectAsState()
    val contactText = viewModel.contactText.collectAsState()
    val contacts = viewModel.systemContacts.collectAsState()
    val tags by viewModel.tags.collectAsState()
    val allTags by viewModel.allTags.collectAsState()

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = {
                if (viewModel.saveShortcut())
                    onGoBack()
            }) {
                Icon(painterResource(Res.drawable.baseline_save_24), null)
            }
        }) {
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

        val requestContacts = rememberContactsPermissionRequest(
            useContacts = viewModel.useContacts,
            onCanReadContactsChange = viewModel::setCanReadContacts
        )

        TransactionEditForm(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            mode = EditFormMode.Shortcut(
                shortTitle = shortText,
                onShortTitleChange = viewModel::setShortText,
                longTitle = longText,
                onLongTitleChange = viewModel::setLongText
            ),
            fieldsOrder = fieldsOrder,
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
            accountNameText = accountName,
            accountBalanceText = accountBalance,
            onAccountChangeRequest = { onAccountSelectRequest(viewModel.getAccountId()) },
            confirmedValue = confirmed,
            onConfirmedChange = viewModel::setConfirmed,
            memoText = memoText,
            onMemoChange = viewModel::setMemo,
            projectText = projectText,
            onProjectChangeRequest = { onProjectSelectRequest(viewModel.getProjectId()) },
            onProjectClear = { viewModel.setProjectId(null) },
            contactText = contactText,
            onContactChange = viewModel::setContact,
            tags = tags,
            allTags = allTags,
            onAddTag = viewModel::addTag,
            onRemoveTag = viewModel::removeTag,
            contactSuggestions = contacts,
            onGetContactSuggestions = requestContacts
        )
    }
}
