package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.ProjectUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitUiModel
import java.math.BigDecimal
import java.util.UUID

@Composable
fun TransactionEditSplitContent(
    modifier: Modifier = Modifier,
    transactionAmount: State<String>,
    splits: ImmutableList<SplitUiModel>
) {
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(
                    text = stringResource(id = R.string.AmountText),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = transactionAmount.value,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Row {
                    Text(
                        text = "not considered:",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "$123.45",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                Row {
                    Text(
                        stringResource(id = R.string.splits_sum_amount),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "$123.45",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
        LazyColumn {
            items(items = splits, key = { it.id }) {
                Column(modifier = Modifier.padding(vertical = 16.dp)) {
                    Text(
                        text = it.category?.fullName ?: stringResource(id = R.string.EmptyText),
                        maxLines = 1,
                        softWrap = false,
                        fontSize = 24.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = it.project?.name ?: stringResource(id = R.string.EmptyText),
                            maxLines = 1,
                            softWrap = false,
                            fontSize = 20.sp
                        )
                        Text(
                            text = it.amount.text,
                            maxLines = 1,
                            softWrap = false,
                            fontSize = 20.sp
                        )
                    }
                    if (it.memo.isNotBlank())
                        Text(text = it.memo)
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewTransactionEditSplitContent() {
    AppTheme {
        TransactionEditSplitContent(
            transactionAmount = remember { mutableStateOf("$745.12") },
            splits = persistentListOf(
                SplitUiModel(
                    id = UUID.randomUUID(),
                    amount = Amount.ExpenseAmount("$-12.3", BigDecimal.ZERO),
                    category = CategoryUiModel.ExpenseCategoryUiModel(
                        UUID.randomUUID(),
                        "",
                        "",
                        "Cafe"
                    ),
                    memo = "Coffee"
                ),
                SplitUiModel(
                    id = UUID.randomUUID(),
                    amount = Amount.ExpenseAmount("$-12.3", BigDecimal.ZERO),
                    category = CategoryUiModel.ExpenseCategoryUiModel(
                        UUID.randomUUID(),
                        "",
                        "",
                        "Cafe"
                    ),
                    project = ProjectUiModel(UUID.randomUUID(), "Wife"),
                    memo = "Coffee"
                ),
                SplitUiModel(
                    id = UUID.randomUUID(),
                    amount = Amount.ExpenseAmount("$-12.3", BigDecimal.ZERO),
                    category = CategoryUiModel.ExpenseCategoryUiModel(
                        UUID.randomUUID(),
                        "",
                        "",
                        "Cafe"
                    ),
                    project = ProjectUiModel(UUID.randomUUID(), "Kids"),
                    memo = "Sweets"
                )
            )
        )
    }
}