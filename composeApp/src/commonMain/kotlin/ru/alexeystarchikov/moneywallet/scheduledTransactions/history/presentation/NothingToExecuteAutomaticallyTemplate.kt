package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_nothing_to_execute_automatically
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel

@Composable
fun NothingToExecuteAutomaticallyTemplate(
    position: TimelineNodePosition,
    item: HistoryItemModel
) {
    TimelineNode(
        position = position,
        circleParameters = CircleParametersDefaults.circleParameters(
            backgroundColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            stroke = StrokeParameters(color = MaterialTheme.colorScheme.primary, width = 4.dp)
        ),
        lineParameters = LineParametersDefaults.dash(MaterialTheme.colorScheme.primary)
    ) { modifier ->
        Column(
            modifier = modifier.padding(vertical = 10.dp, horizontal = 8.dp)
        ) {
            Text(
                text = stringResource(Res.string.schedule_history_edit_type_nothing_to_execute_automatically),
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = item.processingDateText,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Preview
@Composable
fun NothingToExecuteAutomaticallyTemplatePreview() {
    NothingToExecuteAutomaticallyTemplate(
        position = TimelineNodePosition.MIDDLE,
        item = HistoryItemModel(
            "",
            ScheduleEditHistory.Create,
            processingDateText = "13.11.2023 11:34",
            receiverName = "Some receiver",
            accountName = "My cash",
            amount = Amount.IncomeAmount("$100", BigDecimal.ZERO),
            categoryName = "Cat1:Cat2",
            projectName = "Project1:Project2",
            memo = "Some notes for the scheduled transaction",
            hasSplits = false,
            otherAccountName = null,
            type = ScheduleType.EveryDay,
            repeatPeriod = null,
            repeatCount = null,
            nextPayDateText = "23.11.2023",
            payedCount = 0
        )
    )
}
