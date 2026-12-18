package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.uikit.generated.resources.Res as UikitRes
import moneywallet.uikit.generated.resources.baseline_search_24
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList

@Composable
fun SelectTagsDialogContent(
    tags: ImmutableList<String>,
    selected: ImmutableList<String>,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val selectedState = remember { mutableStateListOf(*selected.toTypedArray()) }
    AlertDialog(
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                var searchQuery by remember { mutableStateOf("") }

                TextField(
                    modifier = Modifier
                        .fillMaxWidth(),
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { Icon(painterResource(UikitRes.drawable.baseline_search_24), null) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )

                Spacer(modifier = Modifier.size(16.dp))

                val tagsToRender = remember(tags, searchQuery) {
                    tags.filter {
                        searchQuery.isBlank() || it.contains(
                            searchQuery,
                            ignoreCase = true
                        )
                    }
                }

                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(
                        items = tagsToRender,
                        key = { it }
                    ) { tag ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = selectedState.contains(tag),
                                    onClick = {
                                        if (selectedState.contains(tag))
                                            selectedState.remove(tag)
                                        else
                                            selectedState.add(tag)
                                    },
                                    role = Role.Checkbox
                                )
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = selectedState.contains(tag),
                                onCheckedChange = null
                            )
                            Text(
                                modifier = Modifier.padding(start = 16.dp),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 18.sp,
                                text = tag,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        },
        onDismissRequest = onDismiss,
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedState) }) {
                Text(stringResource(Res.string.dialog_ok))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewSelectTagsDialogContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        SelectTagsDialogContent(
            tags = (1..5).map { "Tag $it" }.toImmutableList(),
            selected = listOf("Tag 2", "Tag 5").toImmutableList(),
            onConfirm = {},
            onDismiss = {}
        )
    }
}
