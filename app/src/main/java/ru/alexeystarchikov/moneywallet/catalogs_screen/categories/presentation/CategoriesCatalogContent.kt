package ru.alexeystarchikov.moneywallet.catalogs_screen.categories.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@Composable
fun CategoriesCatalogContent(
    modifier: Modifier = Modifier,
    categories: ImmutableList<CategoryUiModel>
) {
    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = { /*TODO*/ }) {
                Icon(Icons.Default.Add, null)
            }
        }
    ) { contentPadding ->
        LazyColumn(modifier = Modifier.padding(contentPadding)) {
            items(items = categories, key = { it.id }) {
                Row(modifier = Modifier
                    .clickable {  }
                    .padding(16.dp)) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = it.name,
                        maxLines = 1,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 20.sp
                        )
                    )
                    val isIncome = it is CategoryUiModel.IncomeCategoryUiModel
                    Text(
                        text = stringResource(id = if (isIncome) R.string.category_type_income_short else R.string.category_type_expense_short),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = if (isIncome) customColors.amountPositiveColor else customColors.amountNegativeColor,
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
            categories = persistentListOf()
        )
    }
}