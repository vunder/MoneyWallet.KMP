package ru.alexeystarchikov.moneywallet.tags

import android.content.DialogInterface
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.catalogs_screen.tags.presentation.TagsCatalogContent
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel

@AndroidEntryPoint
class TagsCatalogFragment : ComposableFragmentBase() {
    private val viewModel: TagsViewModel by activityViewModels()

    @Composable
    override fun ComposableContent() {
        val tags by viewModel.tags.collectAsState()

        TagsCatalogContent(
            tags = tags,
            onAddClick = { /*TODO*/ },
            onLongClick = {}
        )
    }

    private fun edit(tag: Tag) {
        lifecycleScope.launch {
            TagDialogFragment.edit(parentFragmentManager, tag.id).collect()
        }
    }

    private fun delete(tag: Tag) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.tag_delete_title)
            .setMessage(getString(R.string.tag_delete_message, tag.name.trim()))
            .setNegativeButton(R.string.dialog_no, null)
            .setPositiveButton(R.string.tag_delete_button_yes) { _: DialogInterface?, _: Int ->
                viewModel.delete(tag)
            }
            .setCancelable(true)
            .show()
    }

    companion object {
        fun newInstance(): TagsCatalogFragment =
            TagsCatalogFragment()
    }
}
