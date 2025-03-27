package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import com.yeocak.timelineview.TimelineView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import com.ionspin.kotlin.bignum.decimal.BigDecimal

@Composable
fun PostponeTemplate(item: HistoryItemModel) {
    ConstraintLayout(modifier = Modifier.fillMaxWidth()) {
        val (node, data) = createRefs()

        TimelineView.SingleNode(
            modifier = Modifier.constrainAs(node) {
                height = Dimension.fillToConstraints
                top.linkTo(parent.top)
                bottom.linkTo(parent.bottom)
            },
            color = MaterialTheme.colorScheme.primary,
            nodeType = TimelineView.NodeType.SPACER,
            nodeSize = 50f,
            isDashed = true,
            isChecked = false
        )

        Column(
            modifier = Modifier
                .padding(vertical = 10.dp, horizontal = 8.dp)
                .constrainAs(data) {
                    width = Dimension.fillToConstraints
                    start.linkTo(node.end)
                    end.linkTo(parent.end)
                }
        ) {
            Text(
                text = stringResource(id = R.string.schedule_history_edit_type_postpone),
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = item.processingDateText,
                style = MaterialTheme.typography.bodyLarge
            )
            Row(modifier = Modifier) {
                Text(
                    text = stringResource(id = R.string.schedule_history_edit_type_skip_next),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    modifier = Modifier.padding(start = 4.dp),
                    text = item.nextPayDateText,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Preview
@Composable
fun PostponeTemplatePreview() {
    PostponeTemplate(
        HistoryItemModel(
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
