package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.persistentListOf
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dashboard_categories_other
import moneywallet.composeapp.generated.resources.dashboard_categories_total
import moneywallet.composeapp.generated.resources.dashboard_widget_categories
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.CategoriesPieUiState
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.CategorySliceUiModel
import kotlin.math.roundToInt

/** Categories pie (#81): donut of expenses by root category (top 4 + "Other"), total in the centre, legend with shares. */
@Composable
internal fun CategoriesPieWidget(pie: CategoriesPieUiState) {
    if (pie.slices.isEmpty()) return
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard-categories"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = stringResource(Res.string.dashboard_widget_categories),
                style = MaterialTheme.typography.titleMedium
            )
            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = size.minDimension * 0.18f
                        val inset = stroke / 2
                        var start = -90f
                        pie.slices.forEachIndexed { i, s ->
                            val sweep = s.share * 360f
                            drawArc(
                                color = pieColor(i, s),
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke)
                            )
                            start += sweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(pie.totalText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            stringResource(Res.string.dashboard_categories_total),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    pie.slices.forEachIndexed { i, s ->
                        if (i > 0) HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .testTag("dashboard-category-slice"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .background(
                                        pieColor(i, s),
                                        CircleShape
                                    )
                            )
                            Text(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 8.dp),
                                text = s.name ?: stringResource(Res.string.dashboard_categories_other),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (s.name == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${(s.share * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Mockup palette: 4 category colours, then the neutral "Other". */
private val PieColors = listOf(Color(0xFF6750A4), Color(0xFFF59E0B), Color(0xFF0EA5E9), Color(0xFFEC4899), Color(0xFFCBD5E1))

private fun pieColor(index: Int, slice: CategorySliceUiModel) =
    if (slice.name == null) PieColors.last() else PieColors[index.coerceAtMost(PieColors.lastIndex - 1)]

@Preview
@Composable
private fun PreviewCategoriesPieWidget() {
    AppTheme {
        CategoriesPieWidget(
            CategoriesPieUiState(
                slices = persistentListOf(
                    CategorySliceUiModel("Communication", "-2 714 Kč", .34f),
                    CategorySliceUiModel("Groceries", "-1 915 Kč", .24f),
                    CategorySliceUiModel("Cafe", "-1 437 Kč", .18f),
                    CategorySliceUiModel("Subscriptions", "-1 117 Kč", .14f),
                    CategorySliceUiModel(null, "-798 Kč", .10f)
                ),
                totalText = "-7 981 Kč"
            )
        )
    }
}
