package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.transaction_editor_images_need_to_resize_resized
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun TransactionImageResizeDoneDialog(
    visibleState: State<Boolean>,
    currentSize: State<Int>,
    onDismiss: () -> Unit
) {
    if (visibleState.value) {
        AlertDialog(
            title = {
                Text(
                    stringResource(
                        Res.string.transaction_editor_images_need_to_resize_resized,
                        (currentSize.value / 1024f / 1024f).format(2)
                    )
                )
            },
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.dialog_ok))
                }
            }
        )
    }
}

@Preview
@Composable
private fun PreviewTransactionImageResizeDoneDialog() {
    AppTheme {
        TransactionImageResizeDoneDialog(
            visibleState = remember { mutableStateOf(true) },
            currentSize = remember { mutableIntStateOf(123456) },
            onDismiss = {}
        )
    }
}
