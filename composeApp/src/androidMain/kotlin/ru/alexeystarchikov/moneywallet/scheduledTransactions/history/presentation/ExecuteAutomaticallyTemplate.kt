package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pageview
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.constraintlayout.compose.Visibility
import com.yeocak.timelineview.TimelineView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import com.ionspin.kotlin.bignum.decimal.BigDecimal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExecuteAutomaticallyTemplate(
    item: HistoryItemModel,
    prevItem: HistoryItemModel?,
    viewTransactionClick: () -> Unit
) {
    ConstraintLayout(modifier = Modifier.fillMaxWidth()) {
        val (node, data) = createRefs()

        TimelineView.SingleNode(
            modifier = Modifier.constrainAs(node) {
                height = Dimension.fillToConstraints
                top.linkTo(parent.top)
                bottom.linkTo(parent.bottom)
            },
            color = MaterialTheme.colorScheme.primary,
            nodeType = TimelineView.NodeType.MIDDLE,
            nodeSize = 50f,
            isDashed = false,
            isChecked = true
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(id = R.string.schedule_history_edit_type_execute_automatically),
                    style = MaterialTheme.typography.headlineMedium
                )
                if (item.hasTransaction) {
                    IconButton(onClick = viewTransactionClick) {
                        Icon(Icons.Default.Pageview, null)
                    }
                }
            }
            Text(
                text = item.processingDateText,
                style = MaterialTheme.typography.bodyLarge
            )
            prevItem?.let {
                Row {
                    Text(
                        text = stringResource(id = R.string.schedule_history_planned_date),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        modifier = Modifier.padding(start = 4.dp),
                        text = prevItem.nextPayDateText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Row {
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

            ConstraintLayout(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                val (category, receiver, project, amountLayout) = createRefs()

                val categoryText = if (item.amount is Amount.TransferAmount) {
                    if (item.amount.isIncome)
                        stringResource(id = R.string.transfer_source, item.otherAccountName ?: "")
                    else
                        stringResource(id = R.string.transfer_dest, item.otherAccountName ?: "")
                } else {
                    item.categoryName
                }
                Text(
                    modifier = Modifier.constrainAs(category) {
                        width = Dimension.fillToConstraints
                        start.linkTo(parent.start)
                        top.linkTo(parent.top)
                        end.linkTo(amountLayout.start)
                        visibility =
                            if (categoryText.isNullOrBlank()) Visibility.Gone else Visibility.Visible
                    },
                    text = categoryText ?: "",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    modifier = Modifier.constrainAs(receiver) {
                        width = Dimension.fillToConstraints
                        start.linkTo(parent.start)
                        top.linkTo(category.bottom)
                        end.linkTo(amountLayout.start)
                        visibility =
                            if (item.receiverName.isNullOrBlank()) Visibility.Gone else Visibility.Visible
                    },
                    text = item.receiverName ?: "",
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    modifier = Modifier.constrainAs(project) {
                        width = Dimension.fillToConstraints
                        start.linkTo(parent.start)
                        top.linkTo(receiver.bottom)
                        end.linkTo(amountLayout.start)
                        visibility =
                            if (item.projectName.isNullOrBlank()) Visibility.Gone else Visibility.Visible
                    },
                    text = item.projectName ?: "",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Amount and account
                Column(
                    modifier = Modifier.constrainAs(amountLayout) {
                        end.linkTo(parent.end)
                        top.linkTo(parent.top)
                    },
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = item.amount.text
                    )
                    Text(
                        text = item.accountName,
                        fontSize = 12.sp
                    )
                }
            }
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = item.memo ?: "",
                fontSize = 10.sp
            )
            if (item.tags.isNotEmpty()) {
                Spacer(Modifier.size(4.dp))
                FlowRow {
                    item.tags.forEach {
                        Text(
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .background(
                                    MaterialTheme.colorScheme.inverseOnSurface,
                                    RoundedCornerShape(35)
                                )
                                .padding(horizontal = 4.dp),
                            text = it,
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface)
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun ExecuteAutomaticallyTemplatePreview() {
    ExecuteAutomaticallyTemplate(
        item = HistoryItemModel(
            id = "",
            editMode = ScheduleEditHistory.Create,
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
            payedCount = 0,
            tags = listOf("123", "abc", "123:abc")
        ),
        prevItem = HistoryItemModel(
            id = "",
            editMode = ScheduleEditHistory.Create,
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
            nextPayDateText = "23.12.2023",
            payedCount = 0
        ),
        viewTransactionClick = {}
    )
}

@Preview
@Composable
fun ExecuteAutomaticallyTemplateWithTransactionPreview() {
    ExecuteAutomaticallyTemplate(
        item = HistoryItemModel(
            id = "",
            editMode = ScheduleEditHistory.Create,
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
            payedCount = 0,
            hasTransaction = true
        ),
        prevItem = HistoryItemModel(
            id = "",
            editMode = ScheduleEditHistory.Create,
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
            nextPayDateText = "23.12.2023",
            payedCount = 0
        ),
        viewTransactionClick = {}
    )
}
