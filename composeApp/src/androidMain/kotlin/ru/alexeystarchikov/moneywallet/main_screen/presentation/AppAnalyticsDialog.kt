package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import ru.alexeystarchikov.moneywallet.R

@Composable
fun AppAnalyticsDialog(
    onAgree: () -> Unit,
    onDisagree: () -> Unit
) {
    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = false),
        title = { Text(stringResource(R.string.prefs_app_analytics)) },
        text = { Text(stringResource(R.string.prefs_app_analytics_collect_warning)) },
        onDismissRequest = onDisagree,
        dismissButton = {
            TextButton(
                onClick = onDisagree
            ) {
                Text(stringResource(id = R.string.prefs_app_analytics_ignore))
            }
        },
        confirmButton = {
            TextButton(
                onClick = onAgree
            ) {
                Text(stringResource(id = R.string.prefs_app_analytics_collect))
            }
        }
    )
}