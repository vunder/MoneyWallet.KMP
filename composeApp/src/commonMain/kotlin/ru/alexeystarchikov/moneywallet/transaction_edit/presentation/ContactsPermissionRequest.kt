package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.presentation.dialogs.ContactsPermissionRationaleDialog

/**
 * Reports whether contacts can be read and shows the rationale dialog when needed
 * @return a function that asks for the permission, at most once per screen
 */
@Composable
fun rememberContactsPermissionRequest(
    useContacts: Flow<Boolean>,
    onCanReadContactsChange: (Boolean) -> Unit
): () -> Unit {
    val permissionsController = koinInject<PermissionsController>()

    LaunchedEffect(LocalLifecycleOwner.current.lifecycle) {
        onCanReadContactsChange(permissionsController.hasContactsPermission())
    }

    var askedForContacts by rememberSaveable { mutableStateOf(false) }
    var showContactsRationalDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(askedForContacts) {
        if (useContacts.first() && askedForContacts && !permissionsController.hasContactsPermission()) {
            permissionsController.requestContactsPermission(
                granted = { onCanReadContactsChange(true) },
                declined = { showRational ->
                    onCanReadContactsChange(false)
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
                    granted = { onCanReadContactsChange(true) },
                    declined = { onCanReadContactsChange(false) }
                )
            },
            onDeny = { showContactsRationalDialog = false }
        )
    }

    return { askedForContacts = true }
}
