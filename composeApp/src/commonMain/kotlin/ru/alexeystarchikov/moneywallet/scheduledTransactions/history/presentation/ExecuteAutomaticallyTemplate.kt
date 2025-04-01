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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import androidx.constraintlayout.compose.Visibility
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_execute_automatically
import moneywallet.composeapp.generated.resources.schedule_history_edit_type_skip_next
import moneywallet.composeapp.generated.resources.schedule_history_planned_date
import moneywallet.composeapp.generated.resources.transfer_dest
import moneywallet.composeapp.generated.resources.transfer_source
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExecuteAutomaticallyTemplate(
    position: TimelineNodePosition,
    item: HistoryItemModel,
    prevItem: HistoryItemModel?,
    viewTransactionClick: () -> Unit
) {
    TimelineNode(
        position = position,
        circleParameters = CircleParametersDefaults.circleParameters(
            backgroundColor = MaterialTheme.colorScheme.primary,
            stroke = StrokeParameters(color = MaterialTheme.colorScheme.primary, width = 4.dp)
        ),
        lineParameters = LineParametersDefaults.solid(MaterialTheme.colorScheme.primary),
        onClick = {
            if (item.hasTransaction) {
                viewTransactionClick()
            }
        }
    ) { modifier ->
        Column(
            modifier = modifier.padding(vertical = 10.dp, horizontal = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(Res.string.schedule_history_edit_type_execute_automatically),
                    style = MaterialTheme.typography.headlineMedium
                )
                if (item.hasTransaction) {
                    Icon(Icons.Default.Pageview, null)
                }
            }
            Text(
                text = item.processingDateText,
                style = MaterialTheme.typography.bodyLarge
            )
            prevItem?.let {
                Row {
                    Text(
                        text = stringResource(Res.string.schedule_history_planned_date),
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
                    text = stringResource(Res.string.schedule_history_edit_type_skip_next),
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
                        stringResource(Res.string.transfer_source, item.otherAccountName ?: "")
                    else
                        stringResource(Res.string.transfer_dest, item.otherAccountName ?: "")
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
        position = TimelineNodePosition.MIDDLE,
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
        position = TimelineNodePosition.MIDDLE,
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
