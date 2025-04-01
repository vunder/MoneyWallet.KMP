package ru.alexeystarchikov.moneywallet.catalogs_screen.categories.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.category_type_expense_short
import moneywallet.composeapp.generated.resources.category_type_income_short
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoriesCatalogContent(
    modifier: Modifier = Modifier,
    categories: ImmutableList<CategoryUiModel>,
    onAddClick: () -> Unit,
    onLongClick: (CategoryUiModel) -> Unit = {}
) {
    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Default.Add, null)
            }
        }
    ) { contentPadding ->
        LazyColumn(modifier = Modifier.padding(contentPadding)) {
            items(items = categories, key = { it.id }) {
                Row(
                    modifier = Modifier
                        .combinedClickable(onClick = {}, onLongClick = { onLongClick(it) })
                        .padding(16.dp)
                        .animateItem()
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = it.name,
                        maxLines = 1,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 18.sp
                        )
                    )
                    val isIncome = it is CategoryUiModel.IncomeCategoryUiModel
                    Text(
                        text = stringResource(if (isIncome) Res.string.category_type_income_short else Res.string.category_type_expense_short),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = if (isIncome) customColors.amountPositiveColor else customColors.amountNegativeColor,
                            fontSize = 18.sp
                        )
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewCategoriesCatalogContent() {
    AppTheme {
        CategoriesCatalogContent(
            categories = persistentListOf(),
            onAddClick = {}
        )
    }
}