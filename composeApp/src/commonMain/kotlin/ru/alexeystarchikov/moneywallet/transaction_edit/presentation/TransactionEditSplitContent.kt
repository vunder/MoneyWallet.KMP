package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.EmptyText
import moneywallet.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.ProjectUiModel
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitSumAmount
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitUiModel
import kotlin.uuid.Uuid

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionEditSplitContent(
    modifier: Modifier = Modifier,
    transactionAmount: State<String>,
    sumAmount: State<SplitSumAmount>,
    splits: ImmutableList<SplitUiModel>,
    onSplitClick: (SplitUiModel) -> Unit,
    onSplitLongClick: (SplitUiModel) -> Unit,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AmountInSplitsComponent(transactionAmount)

            Column(horizontalAlignment = Alignment.End) {
                SplitNotAssignedComponent(sumAmount)
                SplitSumComponent(sumAmount)
            }
        }
        Spacer(Modifier.size(8.dp))
        LazyColumn {
            items(items = splits, key = { it.id }) {
                val click = Modifier.combinedClickable(
                    onClick = { onSplitClick(it) },
                    onLongClick = { onSplitLongClick(it) }
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(click)
                        .padding(vertical = 16.dp)
                        .animateItem()
                ) {
                    Text(
                        text =
                            if (it.category is CategoryUiModel.Empty)
                                stringResource(Res.string.EmptyText)
                            else
                                it.category.fullName,
                        maxLines = 1,
                        softWrap = false,
                        fontSize = 24.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            text = it.project?.name ?: stringResource(Res.string.EmptyText),
                            maxLines = 1,
                            softWrap = false,
                            fontSize = 20.sp
                        )
                        Text(
                            text = it.amount.text,
                            maxLines = 1,
                            softWrap = false,
                            fontSize = 20.sp,
                            textAlign = TextAlign.End
                        )
                    }
                    if (it.memo.isNotBlank())
                        Text(text = it.memo)
                }
            }
        }
    }
}

//@PreviewLightDark
@Preview
@Composable
private fun PreviewTransactionEditSplitContent() {
    AppTheme {
        TransactionEditSplitContent(
            transactionAmount = remember { mutableStateOf("$745.12") },
            sumAmount = remember { mutableStateOf(SplitSumAmount.Normal("")) },
            splits = persistentListOf(
                SplitUiModel(
                    id = Uuid.new(),
                    amount = Amount.ExpenseAmount("$-12.3", BigDecimal.ZERO),
                    category = CategoryUiModel.ExpenseCategoryUiModel(
                        Uuid.new(),
                        "",
                        "",
                        "Cafe"
                    ),
                    memo = "Coffee"
                ),
                SplitUiModel(
                    id = Uuid.new(),
                    amount = Amount.ExpenseAmount("$-12.3", BigDecimal.ZERO),
                    category = CategoryUiModel.ExpenseCategoryUiModel(
                        Uuid.new(),
                        "",
                        "",
                        "Cafe"
                    ),
                    project = ProjectUiModel(Uuid.new(), "Wife"),
                    memo = "Coffee"
                ),
                SplitUiModel(
                    id = Uuid.new(),
                    amount = Amount.ExpenseAmount("$-12.3", BigDecimal.ZERO),
                    category = CategoryUiModel.ExpenseCategoryUiModel(
                        Uuid.new(),
                        "",
                        "",
                        "Cafe"
                    ),
                    project = ProjectUiModel(
                        Uuid.new(),
                        "Kids:1234567890:qwerty:SomeLongText"
                    ),
                    memo = "Sweets"
                )
            ),
            onSplitClick = {},
            onSplitLongClick = {}
        )
    }
}