package ru.alexeystarchikov.moneywallet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.catalogs_screen.categories.presentation.CategoriesCatalogContent
import ru.alexeystarchikov.moneywallet.catalogs_screen.categories.presentation.CategoryBottomSheet
import ru.alexeystarchikov.moneywallet.catalogs_screen.categories.presentation.CategoryDeleteDialog
import ru.alexeystarchikov.moneywallet.dialogs.CategoryDialogFragment
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel

@AndroidEntryPoint
class CategoriesCatalogFragment : ComposableFragmentBase() {
    private val viewModel: CategoriesViewModel by activityViewModels()

    @Composable
    override fun ComposableContent() {
        var category2Delete by remember { mutableStateOf<CategoryUiModel?>(null) }
        if (category2Delete != null) {
            CategoryDeleteDialog(
                name = category2Delete!!.sourceName,
                onDismiss = { category2Delete = null },
                onConfirm = {
                    viewModel.delete(category2Delete!!.id)
                    category2Delete = null
                }
            )
        }

        var selectedCategory by remember { mutableStateOf<CategoryUiModel?>(null) }
        if (selectedCategory != null) {
            CategoryBottomSheet(
                name = selectedCategory!!.sourceName,
                onDismiss = { selectedCategory = null },
                onEditClick = {
                    edit(Category(id = selectedCategory!!.id))
                    selectedCategory = null
                },
                onDeleteClick = {
                    category2Delete = selectedCategory
                    selectedCategory = null
                }
            )
        }

        val categories by viewModel.categories.collectAsState()
        CategoriesCatalogContent(
            modifier = Modifier,//.padding(16.dp),
            categories = categories,
            onAddClick = { addCategory() },
            onLongClick = { selectedCategory = it }
        )
    }

//    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
//        menuInflater.inflate(R.menu.menu_catalogs_receivers, menu)
//        val searchView = menu.findItem(R.id.account_details_menu_search).actionView as SearchView
//
//        lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.STARTED) {
//                searchView.collectLatestChange { viewModel.setQuery(it) }
//            }
//        }
//    }

    private fun addCategory() {
        lifecycleScope.launch {
            CategoryDialogFragment.edit(parentFragmentManager, emptyGuid()).collect()
        }
    }

    private fun edit(category: Category) {
        lifecycleScope.launch {
            CategoryDialogFragment.edit(parentFragmentManager, category.id)
                .collect { }
        }
    }

    companion object {
        fun newInstance(): CategoriesCatalogFragment =
            CategoriesCatalogFragment()
    }
}
