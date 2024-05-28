package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.presentation.AutoCompleteTextField
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsComponent(
    tags: MutableList<String>,
    allTags: PersistentList<String>,
    modifier: Modifier = Modifier
) {
    var text by remember { mutableStateOf("") }
    Column(modifier = modifier) {
        AutoCompleteTextField(
            modifier = Modifier.fillMaxWidth(),
            label = stringResource(id = R.string.transaction_editor_field_tags),
            value = text,
            onValueChange = { text = it },
            suggestions = allTags - tags.toSet(),
            onQuery = { it.contains(text) },
            onItemClick = {
                tags.add(text)
                text = ""
            },
            itemContent = { Text(it) },
            onPressEnter = {
                if (text.isNotEmpty() && !tags.contains(text)) {
                    tags.add(text)
                    text = ""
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
                            Icons.Default.Cancel,
                            null,
                            Modifier
                                .size(InputChipDefaults.AvatarSize)
                                .clickable { tags.remove(tagText) }
                        )
                    }
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewTagsComponent() {
    AppTheme {
        TagsComponent(
            tags = remember { mutableListOf("Bill", "Alice", "John", "Bob", "James") },
            allTags = persistentListOf()
        )
    }
}
