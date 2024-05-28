package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isPermissionGranted
import ru.alexeystarchikov.moneywallet.models.NegativeSignUsage
//import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.getContacts
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AmountSelectDialogContent
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import ru.alexeystarchikov.moneywallet.viewModels.TransactionEditViewModel
import java.math.BigDecimal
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
//    val shortText = remember { mutableStateOf(viewModel.shortText) }
//    val longText = remember { mutableStateOf(viewModel.longText) }
//    val account by viewModel.account.collectAsState(initial = null)
//    val amountText by viewModel.amountText.collectAsState(initial = "?")
//    val categoryText by viewModel.categoryText.collectAsState(initial = null)
//    val receiverText by viewModel.receiverText.collectAsState(initial = null)
//    val projectText by viewModel.projectText.collectAsState(initial = null)
//    val confirmation = remember { mutableStateOf(viewModel.isConfirmed) }
//    val memoText = remember { mutableStateOf(viewModel.memoText) }
//    val contactText = remember { mutableStateOf(viewModel.contactText) }
//    val tags = remember { mutableListOf(*viewModel.tags) }
//    val allTags by viewModel.allTags.collectAsState()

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

//    val localContext = LocalContext.current
//    var systemContacts by remember {
//        mutableStateOf(
//            if (localContext.isPermissionGranted(Manifest.permission.READ_CONTACTS))
//                getContacts(localContext)
//            else
//                emptyList()
//        )
//    }
//    val requestContactsLauncher =
//        rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) {
//            if (!it)
//                return@rememberLauncherForActivityResult
//            systemContacts = getContacts(localContext).toImmutableList()
//        }
//
//    TransactionEditParametersContent(
//        modifier = modifier,
//        shortTitleText = shortText,
//        longTitleText = longText,
//        amountText = amountText,
//        onAmountChangeRequest = {
//            amountDialog = true
//        },
//        categoryText = categoryText,
//        onCategoryChangeRequest = { onCategoryChangeRequest(viewModel.getCategoryId()) },
//        onCategoryClear = { viewModel.setCategoryId(null) },
//        receiverText = receiverText,
//        onReceiverChangeRequest = { onReceiverChangeRequest(viewModel.getReceiverId()) },
//        onReceiverClear = { viewModel.setReceiverId(null) },
//        accountNameText = account?.account?.name ?: "",
//        accountBalanceText = account?.currency?.amountToText(
//            account?.account?.balance ?: BigDecimal.ZERO
//        ) ?: "",
//        onAccountChangeRequest = { onAccountSelectRequest(viewModel.getAccountId()) },
//        confirmedValue = confirmation,
//        memoText = memoText,
//        projectText = projectText,
//        onProjectChangeRequest = { onProjectSelectRequest(viewModel.getProjectId()) },
//        onProjectClear = { viewModel.setProjectId(null) },
//        contactText = contactText,
//        tags = tags,
//        allTags = allTags,
//        contactSuggestions = systemContacts.toImmutableList(),
//        onGetContactSuggestions = { requestContactsLauncher.launch(Manifest.permission.READ_CONTACTS) }
//    )
}