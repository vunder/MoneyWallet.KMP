package ru.alexeystarchikov.moneywallet.tags

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.catalogs_screen.tags.presentation.EditTagDialog
import ru.alexeystarchikov.moneywallet.catalogs_screen.tags.presentation.TagBottomSheets
import ru.alexeystarchikov.moneywallet.catalogs_screen.tags.presentation.TagDeleteDialog
import ru.alexeystarchikov.moneywallet.catalogs_screen.tags.presentation.TagsCatalogContent
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel

@AndroidEntryPoint
class TagsCatalogFragment : ComposableFragmentBase() {
    private val viewModel: TagsViewModel by activityViewModels()

    @Composable
    override fun ComposableContent() {
        val tags by viewModel.tags.collectAsState()

        var newTagDialog by remember { mutableStateOf(false) }
        if (newTagDialog) {
            EditTagDialog(
                n = "",
                onConfirm = { name ->
                    viewModel.add(name)
                    newTagDialog = false
                },
                onDismiss = { newTagDialog = false })
        }

        var tag2Edit by remember { mutableStateOf<Tag?>(null) }
        if (tag2Edit != null) {
            EditTagDialog(
                n = tag2Edit!!.name,
                onConfirm = { name ->
                    viewModel.update(
                        id = tag2Edit!!.id,
                        name = name
                    )
                    tag2Edit = null
                },
                onDismiss = { tag2Edit = null }
            )
        }

        var tag2Delete by remember { mutableStateOf<Tag?>(null) }
        if (tag2Delete != null) {
            TagDeleteDialog(
                name = tag2Delete!!.name,
                onDismiss = { tag2Delete = null },
                onConfirm = {
                    viewModel.delete(tag2Delete!!)
                    tag2Delete = null
                }
            )
        }

        var selectedTag by remember { mutableStateOf<Tag?>(null) }
        if (selectedTag != null) {
            TagBottomSheets(
                name = selectedTag!!.name,
                onDismiss = { selectedTag = null },
                onEditClick = {
                    tag2Edit = selectedTag
                    selectedTag = null
                },
                onDeleteClick = {
                    tag2Delete = selectedTag
                    selectedTag = null
                }
            )
        }

        TagsCatalogContent(
            tags = tags,
            onAddClick = { newTagDialog = true },
            onLongClick = { selectedTag = it }
        )
    }

    companion object {
        fun newInstance(): TagsCatalogFragment =
            TagsCatalogFragment()
    }
}
