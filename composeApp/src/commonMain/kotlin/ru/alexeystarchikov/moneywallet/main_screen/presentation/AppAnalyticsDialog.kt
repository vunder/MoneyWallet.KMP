package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_app_analytics
import moneywallet.composeapp.generated.resources.prefs_app_analytics_collect
import moneywallet.composeapp.generated.resources.prefs_app_analytics_collect_warning
import moneywallet.composeapp.generated.resources.prefs_app_analytics_ignore
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun AppAnalyticsDialog(
    onAgree: () -> Unit,
    onDisagree: () -> Unit
) {
    AlertDialog(
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = false),
        title = { Text(stringResource(Res.string.prefs_app_analytics)) },
        text = { Text(stringResource(Res.string.prefs_app_analytics_collect_warning)) },
        onDismissRequest = onDisagree,
        dismissButton = {
            TextButton(
                onClick = onDisagree
            ) {
                Text(stringResource(Res.string.prefs_app_analytics_ignore))
            }
        },
        confirmButton = {
            TextButton(
                onClick = onAgree
            ) {
                Text(stringResource(Res.string.prefs_app_analytics_collect))
            }
        }
    )
}

@Composable
@Preview
private fun PreviewAppAnalyticsDialog() {
    AppTheme {
        AppAnalyticsDialog(
            onAgree = {},
            onDisagree = {}
        )
    }
}