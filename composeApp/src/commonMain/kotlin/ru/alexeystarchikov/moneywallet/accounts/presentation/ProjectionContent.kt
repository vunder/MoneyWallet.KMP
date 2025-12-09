package ru.alexeystarchikov.moneywallet.accounts.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_details_projection_months
import moneywallet.composeapp.generated.resources.account_details_projection_years
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.accounts.domain.ProjectionModel
import ru.alexeystarchikov.moneywallet.accounts.domain.ProjectionUiModel
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.projection.presentation.ProjectionGroupItem

@Composable
fun ProjectionContent(
    modifier: Modifier = Modifier,
    factor: Float,
    onFactorChanged: (Float) -> Unit,
    projection: ImmutableList<Pair<ProjectionModel.ProjectionHeader, ImmutableList<ProjectionUiModel>>>
) {
    val length = remember(factor) { factor.toInt() }
    val label = if (length < 11)
        stringResource(
            Res.string.account_details_projection_months,
            length + 1
        )
    else
        stringResource(
            Res.string.account_details_projection_years,
            length - 10
        )

    Column(modifier = modifier) {
        Text(
            modifier = Modifier.padding(horizontal = 16.dp),
            text = label
        )

        Slider(
            modifier = Modifier.padding(horizontal = 16.dp),
            value = factor,
            onValueChange = onFactorChanged,
            valueRange = 1f..20f
        )

        LazyColumn {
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
                    ProjectionItem(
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
}

@Preview
@Composable
private fun PreviewProjectionContent() {
    AppTheme {
        ProjectionContent(
            factor = 3f,
            onFactorChanged = {},
            projection = persistentListOf()
        )
    }
}
