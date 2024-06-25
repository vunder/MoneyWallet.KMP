package ru.alexeystarchikov.moneywallet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.catalogs_screen.categories.presentation.CategoriesCatalogContent
import ru.alexeystarchikov.moneywallet.catalogs_screen.categories.presentation.CategoryBottomSheet
import ru.alexeystarchikov.moneywallet.catalogs_screen.categories.presentation.CategoryDeleteDialog
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.presentation.dialogs.EditCategoryDialog
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel

@AndroidEntryPoint
class CategoriesCatalogFragment : ComposableFragmentBase() {
    private val viewModel: CategoriesViewModel by activityViewModels()

    @Composable
    override fun ComposableContent() {
        val categories by viewModel.categories.collectAsState()

        var newCategoryDialog by remember { mutableStateOf(false) }
        if (newCategoryDialog) {
            EditCategoryDialog(
                n = "",
                d = "",
                i = null,
                p = null,
                categories = categories,
                onConfirm = { name, description, isIncome, parent ->
                    viewModel.add(
                        name = name,
                        description = description,
                        income = isIncome,
                        parent = parent
                    )
                    newCategoryDialog = false
                },
                onDismiss = { newCategoryDialog = false }
            )
        }

        var category2Edit by remember { mutableStateOf<Category?>(null) }
        if (category2Edit != null) {
            EditCategoryDialog(
                n = category2Edit!!.name,
                d = category2Edit!!.description ?: "",
                i = category2Edit!!.isIncome,
                p = category2Edit?.parentId?.let { categories.firstOrNull { it.id == category2Edit!!.parentId } },
                categories = categories,
                onConfirm = { name, description, isIncome, parent ->
                    viewModel.update(
                        Category(
                            id = category2Edit!!.id,
                            name = name,
                            isIncome = isIncome,
                            description = description.ifBlank { null },
                            fullName = if (parent == null) name else parent.fullName + ":" + name,
                            parentId = parent?.id
                        )
                    )
                    category2Edit = null
                },
                onDismiss = { category2Edit = null }
            )
        }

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
        val coroutineScope = rememberCoroutineScope()
        if (selectedCategory != null) {
            CategoryBottomSheet(
                name = selectedCategory!!.sourceName,
                onDismiss = { selectedCategory = null },
                onEditClick = {
                    coroutineScope.launch {
                        category2Edit = viewModel.getCategory(selectedCategory!!.id)
                        selectedCategory = null
                    }
                },
                onDeleteClick = {
                    category2Delete = selectedCategory
                    selectedCategory = null
                }
            )
        }

        CategoriesCatalogContent(
            modifier = Modifier,//.padding(16.dp),
            categories = categories,
            onAddClick = { newCategoryDialog = true },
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

    companion object {
        fun newInstance(): CategoriesCatalogFragment =
            CategoriesCatalogFragment()
    }
}
