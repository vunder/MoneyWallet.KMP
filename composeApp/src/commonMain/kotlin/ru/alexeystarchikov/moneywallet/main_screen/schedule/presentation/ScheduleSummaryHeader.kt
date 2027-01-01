package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.schedule_coming_in
import moneywallet.composeapp.generated.resources.schedule_going_out
import moneywallet.composeapp.generated.resources.schedule_left_this_month
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleSummary
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

/** What is left to receive and to pay this month */
@Composable
internal fun ScheduleSummaryHeader(summary: ScheduleSummary, modifier: Modifier = Modifier) {
    // Long amounts move "Coming in" and "Going out" under the net amount
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.Bottom
    ) {
        Column(Modifier.padding(end = 16.dp).semantics(mergeDescendants = true) {}) {
            SummaryLabel(stringResource(Res.string.schedule_left_this_month))
            Text(
                text = summary.net,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryAmount(
                label = stringResource(Res.string.schedule_coming_in),
                amount = summary.comingIn,
                color = customColors.dashboardAmountPositiveColor
            )
            SummaryAmount(
                label = stringResource(Res.string.schedule_going_out),
                amount = summary.goingOut,
                color = customColors.dashboardAmountNegativeColor
            )
        }
    }
}

@Composable
private fun SummaryAmount(label: String, amount: String, color: Color) {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.End
    ) {
        SummaryLabel(label)
        Text(
            text = amount,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun SummaryLabel(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant
)
