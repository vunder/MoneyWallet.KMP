package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SendingCrashReportsDialog(
    onDismiss: () -> Unit,
    onSendClick: () -> Unit,
    onDoNotSendClick: () -> Unit,
    onAlwaysSendClick: () -> Unit
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(id = R.string.crash_confirmation_dialog_title)
                )
                Spacer(Modifier.size(16.dp))
                Text(
                    text = stringResource(id = R.string.crash_confirmation_dialog_message)
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onSendClick) {
                        Text(stringResource(id = R.string.crash_confirmation_dialog_send_button))
                    }
                    TextButton(onClick = onDoNotSendClick) {
                        Text(stringResource(id = R.string.crash_confirmation_dialog_not_send_button))
                    }
                    TextButton(onClick = onAlwaysSendClick) {
                        Text(stringResource(id = R.string.crash_confirmation_dialog_always_send_button))
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewSendingCrashReportsDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        SendingCrashReportsDialog(
            onDismiss = {},
            onSendClick = {},
            onDoNotSendClick = {},
            onAlwaysSendClick = {}
        )
    }
}