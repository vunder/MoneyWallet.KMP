package ru.alexeystarchikov.moneywallet.preferences.shared_data.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.shared_data.application.SharedDataPreferencesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedDataPreferencesScreen(
    isSyncEnabled: Boolean,
    isProVersion: Boolean,
    onGotoSync: () -> Unit,
    onGoBack: () -> Unit
) {
    val viewModel = hiltViewModel<SharedDataPreferencesViewModel>()

    var showDialog by remember { mutableStateOf(isSyncEnabled) }
    if (showDialog) {
        BasicAlertDialog(
            properties = DialogProperties(dismissOnClickOutside = false),
            onDismissRequest = {
                showDialog = false
                onGoBack()
            },
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)
        ) {
            Column {
                Text(
                    text = stringResource(id = R.string.prefs_shared_data_sync_warning_title),
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = stringResource(id = R.string.prefs_shared_data_sync_warning_message),
//                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.size(16.dp))

                TextButton(onClick = {
                    showDialog = false
                    viewModel.setEnabled(false)
                    onGotoSync()
                }) {
                    Text(stringResource(id = R.string.prefs_shared_data_sync_warning_reconfigure))
                }

                TextButton(onClick = {
                    showDialog = false
                    onGoBack()
                }) {
                    Text(stringResource(id = R.string.prefs_shared_data_sync_warning_go_back))
                }

                TextButton(onClick = { showDialog = false }) {
                    Text(stringResource(id = R.string.prefs_shared_data_sync_warning_leave))
                }
            }
        }
    }

    SharedDataPreferencesContent(viewModel, isProVersion && !isSyncEnabled)
}
