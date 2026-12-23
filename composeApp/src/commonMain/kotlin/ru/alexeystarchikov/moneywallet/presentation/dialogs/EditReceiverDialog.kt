package ru.alexeystarchikov.moneywallet.presentation.dialogs

import ru.alexeystarchikov.moneywallet.presentation.treeIndent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import moneywallet.composeapp.generated.resources.EmptyText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_drop_down_24
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_save
import moneywallet.composeapp.generated.resources.receiver_description
import moneywallet.composeapp.generated.resources.receiver_edit_receiver
import moneywallet.composeapp.generated.resources.receiver_name
import moneywallet.composeapp.generated.resources.receiver_new_receiver
import moneywallet.composeapp.generated.resources.receiver_parent
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditReceiverDialog(
    initialName: String,
    initialDescription: String,
    parentId: Uuid?,
    possibleParents: List<ReceiverUiModel.SimpleReceiverUiModel>,
    onConfirm: (String, String, Uuid?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var selectedParentId by remember { mutableStateOf(parentId) }

    BasicAlertDialog(
        properties = DialogProperties(dismissOnClickOutside = true),
        onDismissRequest = onDismiss
    ) {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)) {
            Text(
                text = stringResource(if (initialName.isBlank()) Res.string.receiver_new_receiver else Res.string.receiver_edit_receiver),
                style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onSurface)
            )

            Spacer(Modifier.size(8.dp))

            TextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(Res.string.receiver_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )
            TextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(Res.string.receiver_description)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )

            Spacer(Modifier.size(16.dp))

            Text(
                text = stringResource(Res.string.receiver_parent),
                color = MaterialTheme.colorScheme.onSurface
            )
            ParentReceiverSelector(selectedParentId, possibleParents) { selectedParentId = it }

            Spacer(Modifier.size(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.dialog_cancel))
                }
                TextButton(
                    onClick = { onConfirm(name, description, selectedParentId) },
                    enabled = name.isNotBlank()
                ) {
                    Text(stringResource(Res.string.dialog_save))
                }
            }
        }
    }
}

@Composable
private fun ParentReceiverSelector(
    parentId: Uuid?,
    possibleParents: List<ReceiverUiModel.SimpleReceiverUiModel>,
    onSelected: (Uuid?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = possibleParents.firstOrNull { it.id == parentId }?.fullName
                    ?: stringResource(Res.string.EmptyText),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(painterResource(Res.drawable.baseline_arrow_drop_down_24), contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.EmptyText)) },
                onClick = {
                    onSelected(null)
                    expanded = false
                }
            )
            possibleParents.forEach { receiver ->
                DropdownMenuItem(
                    text = {
                        Text(
                            modifier = Modifier.treeIndent(receiver.level),
                            text = receiver.name
                        )
                    },
                    onClick = {
                        onSelected(receiver.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewEditReceiverDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        EditReceiverDialog("123", "", null, emptyList(), { _, _, _ -> }, {})
    }
}
