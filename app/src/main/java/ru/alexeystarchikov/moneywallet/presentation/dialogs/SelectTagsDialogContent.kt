package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SelectTagsDialogContent(
    tags: ImmutableList<String>,
    selected: ImmutableList<String>,
    onSelected: (List<String>) -> Unit
) {

}

@PreviewLightDark
@Composable
private fun PreviewSelectTagsDialogContent() {
    AppTheme {
        SelectTagsDialogContent(
            tags = (1..5).map { it.toString() }.toImmutableList(),
            selected = listOf("2", "5").toImmutableList(),
            onSelected = {}
        )
    }
}
