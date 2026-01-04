package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_cancel_24
import moneywallet.composeapp.generated.resources.transaction_editor_field_tags
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsComponent(
    tags: ImmutableList<String>,
    allTags: ImmutableList<String>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val text = remember { mutableStateOf("") }
    val suggestions = remember(allTags, tags) {
        (allTags - tags).toImmutableList()
    }
    Column(modifier = modifier) {
        AutoCompleteTextField(
            modifier = Modifier.fillMaxWidth(),
            label = stringResource(Res.string.transaction_editor_field_tags),
            value = text,
            onValueChange = { text.value = it },
            suggestions = suggestions,
            onQuery = { it.contains(text.value, ignoreCase = true) },
            onItemClick = {
                onAddTag(it)
                text.value = ""
            },
            itemContent = { Text(it) },
            onPressEnter = {
                val v = text.value
                if (v.isNotEmpty() && !tags.contains(v)) {
                    onAddTag(v)
                    text.value = ""
                }
            }
        )
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tags.forEach { tagText ->
                InputChip(
                    selected = false,
                    shape = RoundedCornerShape(InputChipDefaults.AvatarSize),
                    onClick = {},
                    label = { Text(tagText) },
                    trailingIcon = {
                        Icon(
                            painterResource(Res.drawable.baseline_cancel_24),
                            null,
                            Modifier
                                .size(InputChipDefaults.AvatarSize)
                                .clickable { onRemoveTag(tagText) }
                        )
                    }
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewTagsComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        TagsComponent(
            tags = persistentListOf("Bill", "Alice", "John", "Bob", "James"),
            allTags = persistentListOf(),
            onAddTag = {},
            onRemoveTag = {}
        )
    }
}
