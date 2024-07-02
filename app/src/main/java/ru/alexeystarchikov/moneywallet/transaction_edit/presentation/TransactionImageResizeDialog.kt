package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.background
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
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionImageResizeDialog(
    visibleState: State<Boolean>,
    currentSize: State<Int>,
    onResizeBig: () -> Unit,
    onResizeSmall: () -> Unit,
    onDismiss: () -> Unit
) {
    if (visibleState.value) {
        BasicAlertDialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(dismissOnClickOutside = false),
        ) {
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.transaction_editor_images_need_to_resize_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Spacer(Modifier.size(16.dp))
                    Text(
                        stringResource(
                            id = R.string.transaction_editor_images_need_to_resize_message,
                            currentSize.value / 1024f / 1024f,
                            IMAGE_RECOMMENDED_SIZE / 1024f,
                            IMAGE_MAX_SIZE / 1024f / 1024f
                        )
                    )
                    Spacer(Modifier.size(16.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onResizeSmall) {
                            Text(
                                stringResource(
                                    id = R.string.transaction_editor_images_need_to_resize_resize_max,
                                    IMAGE_MAX_SIZE / 1024f / 1024f
                                )
                            )
                        }

                        TextButton(onClick = onDismiss) {
                            Text(stringResource(id = R.string.transaction_editor_images_need_to_resize_reject))
                        }

                        TextButton(onClick = onResizeBig) {
                            Text(
                                stringResource(
                                    id = R.string.transaction_editor_images_need_to_resize_resize_rec,
                                    IMAGE_RECOMMENDED_SIZE / 1024f
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewTransactionImageResizeDialog() {
    AppTheme {
        TransactionImageResizeDialog(
            visibleState = remember { mutableStateOf(true) },
            currentSize = remember { mutableIntStateOf(123456) },
            onResizeBig = {},
            onResizeSmall = {},
            onDismiss = {}
        )
    }
}