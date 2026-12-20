package ru.alexeystarchikov.moneywallet

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.window.DialogProperties
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.notifications_sync_data
import moneywallet.composeapp.generated.resources.notifications_sync_data_conflict
import moneywallet.composeapp.generated.resources.notifications_sync_data_normal_sync
import moneywallet.composeapp.generated.resources.notifications_sync_data_replace_data_from_server
import moneywallet.composeapp.generated.resources.notifications_sync_title
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.domain.NotificationSyncConflictResolution
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SyncConflictResolutionDialog(
    state: State<NotificationSyncConflictResolution?>,
    visible: Boolean = true,
    onSyncNormal: () -> Unit,
    onSyncRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    if (state.value == null || !visible)
        return

    AlertDialog(
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(stringResource(Res.string.notifications_sync_title)) },
        text = {
            Column {
                Text(stringResource(Res.string.notifications_sync_data_conflict))
                Text(stringResource(Res.string.notifications_sync_data))
            }
        },
        dismissButton = {
            Button(onClick = onSyncRestore) {
                Text(stringResource(Res.string.notifications_sync_data_replace_data_from_server))
            }
        },
        confirmButton = {
            Button(onClick = onSyncNormal) {
                Text(stringResource(Res.string.notifications_sync_data_normal_sync))
            }
        },
        onDismissRequest = onDismiss,
    )
}

@androidx.compose.ui.tooling.preview.Preview
@Composable
private fun PreviewSyncConflictResolutionDialog() {
    AppTheme(isSystemInDarkTheme()) {
        SyncConflictResolutionDialog(
            state = remember {
                mutableStateOf(
                    NotificationSyncConflictResolution.Request(
                        userId = "",
                        authHeader = "",
                        jobType = "",
                        hideEmptyNotifications = false,
                        forceHideNotifications = false,
                        wifiOnly = false
                    )
                )
            },
            onSyncNormal = {},
            onSyncRestore = {},
            onDismiss = {}
        )
    }
}
