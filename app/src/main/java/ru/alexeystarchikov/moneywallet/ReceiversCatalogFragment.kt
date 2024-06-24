package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.presentation.ReceiverBottomSheet
import ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.presentation.ReceiverDeleteDialog
import ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.presentation.ReceiversCatalogContent
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditReceiverDialog
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel

@AndroidEntryPoint
class ReceiversCatalogFragment : ComposableFragmentBase() {
    private val viewModel: ReceiversViewModel by activityViewModels()

    @Composable
    override fun ComposableContent() {
        val receivers by viewModel.receivers.collectAsState()

        var newReceiverDialog by remember { mutableStateOf(false) }
        if (newReceiverDialog) {
            EditReceiverDialog(
                n = "",
                d = "",
                onConfirm = { name, description ->
                    viewModel.add(name, description)
                    newReceiverDialog = false
                },
                onDismiss = { newReceiverDialog = false })
        }

        var receiver2Edit by remember { mutableStateOf<Receiver?>(null) }
        if (receiver2Edit != null) {
            EditReceiverDialog(
                n = receiver2Edit!!.name,
                d = receiver2Edit!!.description ?: "",
                onConfirm = { name, description ->
                    viewModel.update(
                        id = receiver2Edit!!.id,
                        name = name,
                        description = description
                    )
                    receiver2Edit = null
                },
                onDismiss = { receiver2Edit = null }
            )
        }

        var receiver2Delete by remember { mutableStateOf<ReceiverUiModel?>(null) }
        if (receiver2Delete != null) {
            ReceiverDeleteDialog(
                name = receiver2Delete!!.name,
                onDismiss = { receiver2Delete = null },
                onConfirm = {
                    viewModel.delete(receiver2Delete!!)
                    receiver2Delete = null
                }
            )
        }

        var selectedReceiver by remember { mutableStateOf<ReceiverUiModel?>(null) }
        val coroutineScope = rememberCoroutineScope()
        if (selectedReceiver != null) {
            ReceiverBottomSheet(
                name = selectedReceiver!!.name,
                onDismiss = { selectedReceiver = null },
                onEditClick = {
                    coroutineScope.launch {
                        receiver2Edit = viewModel.getReceiver(selectedReceiver!!.id)
                        selectedReceiver = null
                    }
                },
                onDeleteClick = {
                    receiver2Delete = selectedReceiver
                    selectedReceiver = null
                }
            )
        }

        ReceiversCatalogContent(
            receivers = receivers,
            onAddClick = { newReceiverDialog = true },
            onLongClick = { selectedReceiver = it }
        )
    }

    companion object {
        fun newInstance(): ReceiversCatalogFragment {
            val fragment = ReceiversCatalogFragment()
            val args = Bundle()
            //        args.putInt(ARG_ACCOUNT_ID, accountId);
            fragment.arguments = args
            return fragment
        }
    }
}
