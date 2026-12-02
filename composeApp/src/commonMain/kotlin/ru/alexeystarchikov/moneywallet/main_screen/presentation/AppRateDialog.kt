package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.rate_dialog_cancel
import moneywallet.composeapp.generated.resources.rate_dialog_message
import moneywallet.composeapp.generated.resources.rate_dialog_no
import moneywallet.composeapp.generated.resources.rate_dialog_ok
import moneywallet.composeapp.generated.resources.rate_dialog_title
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRateDialog(
    onDismiss: () -> Unit,
    onLaunchReview: () -> Unit,
    onDeclineReview: () -> Unit,
    onReviewLater: () -> Unit
) {
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(Res.string.rate_dialog_title)
                )
                Spacer(Modifier.size(16.dp))
                Text(stringResource(Res.string.rate_dialog_message))

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onLaunchReview) {
                        Text(stringResource(Res.string.rate_dialog_ok))
                    }
                    TextButton(onClick = onDeclineReview) {
                        Text(stringResource(Res.string.rate_dialog_no))
                    }
                    TextButton(onClick = onReviewLater) {
                        Text(stringResource(Res.string.rate_dialog_cancel))
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewAppRateDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AppRateDialog(
            onDismiss = {},
            onLaunchReview = {},
            onDeclineReview = {},
            onReviewLater = {}
        )
    }
}
