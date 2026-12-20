package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import moneywallet.uikit.generated.resources.Res as UikitRes
import moneywallet.uikit.generated.resources.baseline_search_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

@Composable
fun ProjectSelectDialogContent(
    projects: ImmutableList<Project>,
    scrollToItem: Uuid? = null,
    onQueryChange: (String) -> Unit,
    onSelected: (Project) -> Unit,
    isSearchActive: Boolean = false,
    onAddProject: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        var searchQuery by remember { mutableStateOf("") }
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(isSearchActive) {
            if (isSearchActive) {
                focusRequester.requestFocus()
            } else {
                focusRequester.freeFocus()
            }
        }

        TextField(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                onQueryChange(it)
            },
            singleLine = true,
            placeholder = { Icon(painterResource(UikitRes.drawable.baseline_search_24), null) },
            trailingIcon = if (onAddProject != null)
                { ->
                    IconButton(onAddProject) {
                        Icon(
                            painterResource(Res.drawable.baseline_add_24),
                            null
                        )
                    }
                }
            else
                null,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
            )
        )

        Spacer(modifier = Modifier.size(16.dp))

        val lazyListState = rememberLazyListState()
        if (scrollToItem != null && scrollToItem.isNotEmpty()) {
            var scrolled by remember { mutableStateOf(false) }
            if (!scrolled)
                LaunchedEffect(projects) {
                    if (projects.isNotEmpty()) {
                        val index = projects.indexOfFirst { i -> i.id == scrollToItem }
                        if (index >= 0) {
                            lazyListState.scrollToItem(index)
                        }
                        scrolled = true
                    }
                }
        }
        LazyColumn(state = lazyListState) {
            items(
                items = projects,
                key = { it.id }
            ) { item ->
                ProjectListItem(
                    name = item.name,
                    onClick = { onSelected(item) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ProjectListItem(name: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clickable { onClick() }
            .padding(vertical = 12.dp)
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Preview
@Composable
private fun PreviewSelectProjectDialogContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ProjectSelectDialogContent(
            projects = persistentListOf(
                Project(Uuid.new(), "Name 1"),
                Project(Uuid.new(), "Name 2"),
                Project(Uuid.new(), "Name 3")
            ),
            onQueryChange = {},
            onSelected = {}
        )
    }
}
