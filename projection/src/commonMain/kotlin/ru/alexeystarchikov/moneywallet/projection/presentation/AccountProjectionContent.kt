package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionModel
import ru.alexeystarchikov.moneywallet.projection.domain.ProjectionUiModel

@Composable
fun AccountProjectionContent(
    modifier: Modifier = Modifier,
    projection: ImmutableList<Pair<ProjectionModel.ProjectionHeader, ImmutableList<ProjectionUiModel>>>
) {
    LazyColumn(modifier = modifier) {
        projection.forEach { projectionInfo ->
            val header = projectionInfo.first
            val list = projectionInfo.second
            stickyHeader(key = header.date) {
                ProjectionGroupItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    title = header.date,
                    amount = header.amount,
                    balance = header.balance
                )
            }

            items(items = list, key = { it.id }) { projectionItem ->
                AccountProjectionItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .animateItem(),
                    item = projectionItem
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewAccountProjectionContent() {
    AppTheme {
        AccountProjectionContent(
            projection = persistentListOf()
        )
    }
}
