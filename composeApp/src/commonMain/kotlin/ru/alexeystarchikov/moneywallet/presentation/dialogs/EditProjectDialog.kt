package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import moneywallet.composeapp.generated.resources.EmptyText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_drop_down_24
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_save
import moneywallet.composeapp.generated.resources.project_description
import moneywallet.composeapp.generated.resources.project_edit_project
import moneywallet.composeapp.generated.resources.project_name
import moneywallet.composeapp.generated.resources.project_new_project
import moneywallet.composeapp.generated.resources.project_subproject
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProjectDialog(
    n: String,
    d: String,
    p: Project?,
    projects: ImmutableList<Project?>,
    onConfirm: (String, String, Project?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(n) }
    var description by remember { mutableStateOf(d) }
    var parent by remember { mutableStateOf(p ?: projects.firstOrNull()) }
    val scrollState = rememberScrollState()
    LaunchedEffect(parent) {
        scrollState.scrollTo(projects.indexOfFirst { it == parent }.coerceAtLeast(0))
    }

    BasicAlertDialog(
        properties = DialogProperties(dismissOnClickOutside = true),
        onDismissRequest = onDismiss
    ) {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(if (n.isBlank()) Res.string.project_new_project else Res.string.project_edit_project),
                style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onSurface)
            )

            Spacer(Modifier.size(8.dp))

            TextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(Res.string.project_name)) },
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
                label = { Text(stringResource(Res.string.project_description)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )

            Spacer(Modifier.size(16.dp))

            Text(stringResource(Res.string.project_subproject))
            var expanded by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true }
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = parent?.name ?: stringResource(Res.string.EmptyText),
                    maxLines = 1,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                )
                Icon(
                    painterResource(Res.drawable.baseline_arrow_drop_down_24),
                    contentDescription = null
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                scrollState = scrollState
            ) {
                projects.forEach { project ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                text = project?.name ?: stringResource(Res.string.EmptyText),
                            )
                        },
                        onClick = {
                            parent = project
                            expanded = false
                        }
                    )
                }
            }

            Spacer(Modifier.size(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.dialog_cancel))
                }
                TextButton(
                    onClick = { onConfirm(name, description, parent) },
                    enabled = name.isNotBlank()
                ) {
                    Text(stringResource(Res.string.dialog_save))
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewEditProjectDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        EditProjectDialog("123", "", null, persistentListOf(), { _, _, _ -> }, {})
    }
}
