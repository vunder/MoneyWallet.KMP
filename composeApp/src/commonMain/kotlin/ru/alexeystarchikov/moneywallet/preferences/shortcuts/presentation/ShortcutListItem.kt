package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.transactions_kit.generated.resources.Res as TransactionsKitRes
import moneywallet.transactions_kit.generated.resources.baseline_attach_file_24
import moneywallet.composeapp.generated.resources.baseline_delete_24
import moneywallet.transactions_kit.generated.resources.baseline_my_location_24
import moneywallet.transactions_kit.generated.resources.ic_arrow_expense_24dp
import moneywallet.transactions_kit.generated.resources.ic_arrow_income_24dp
import moneywallet.transactions_kit.generated.resources.ic_arrow_transfer_24dp
import moneywallet.transactions_kit.generated.resources.ic_confirmed_black_24dp
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@Composable
fun ShortcutListItem(
    shortText: String,
    longText: String?,
    model: TransactionUiModel.DataUiModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = .2f)),
        shape = RoundedCornerShape(6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        style = MaterialTheme.typography.bodyMedium,
                        text = shortText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    if (longText != null) {
                        Text(
                            style = MaterialTheme.typography.bodyMedium,
                            text = longText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(painterResource(Res.drawable.baseline_delete_24), null)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                // Icons
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp, end = 10.dp, start = 0.dp),
                ) {
                    //Income or Expense
                    DrawableResource(
                        modifier = Modifier
                            .size(14.dp)
                            .offset(x = 4.dp, y = 10.dp),
                        drawableRes = when (model.amount) {
                            is Amount.TransferAmount -> TransactionsKitRes.drawable.ic_arrow_transfer_24dp
                            is Amount.IncomeAmount -> TransactionsKitRes.drawable.ic_arrow_income_24dp
                            else -> TransactionsKitRes.drawable.ic_arrow_expense_24dp
                        },
                        tint = when (model.amount) {
                            is Amount.TransferAmount -> customColors.amountTransferColor
                            is Amount.IncomeAmount -> customColors.amountPositiveColor
                            else -> customColors.amountNegativeColor
                        }
                    )
                    //Location
                    if (model.hasLocation)
                        Icon(
                            modifier = Modifier
                                .size(9.dp)
                                .offset(y = 20.dp),
                            painter = painterResource(TransactionsKitRes.drawable.baseline_my_location_24),
                            tint = MaterialTheme.colorScheme.onSurface,
                            contentDescription = null
                        )
                    //Images
                    if (model.hasImages)
                        Icon(
                            modifier = Modifier
                                .size(10.dp)
                                .offset(y = 1.dp),
                            painter = painterResource(TransactionsKitRes.drawable.baseline_attach_file_24),
                            tint = MaterialTheme.colorScheme.onSurface,
                            contentDescription = null
                        )
                    //Confirmation
                    if (model.isConfirmed)
                        DrawableResource(
                            modifier = Modifier
                                .size(10.dp)
                                .offset(x = 12.dp, y = 16.dp),
                            drawableRes = TransactionsKitRes.drawable.ic_confirmed_black_24dp,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                }
                // Data
                Column(modifier = Modifier.weight(1f)) {
                    val categoryName = model.categoryName
                    if (!categoryName.isNullOrEmpty())
                        Text(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            text = categoryName
                        )
                    val receiverName = model.receiverName
                    if (!receiverName.isNullOrEmpty())
                        Text(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            text = receiverName
                        )
                    val projectName = model.projectName
                    if (!projectName.isNullOrEmpty())
                        Text(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            text = projectName
                        )
                    val memo = model.memo
                    if (!memo.isNullOrEmpty())
                        Text(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 10.sp,
                            text = memo
                        )
                }
                // Amount
                Column(
                    modifier = Modifier,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(style = MaterialTheme.typography.bodyMedium, text = model.amount.text)
                    Text(
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        text = model.accountName ?: ""
                    )
                }
            }
        }
//    TransactionListItem(item = model, onClick = {})
    }
}

@Preview
@Composable
private fun PreviewShortcutListItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ShortcutListItem(
            "Short title",
            "Long shortcut title",
            TransactionUiModel.DataUiModel(
                amount = Amount.ExpenseAmount("$-532.12", BigDecimal.ZERO),
                memo = "Some notes for transaction",
                date = TransactionDate.Unknown,
                hasLocation = true,
                hasImages = true,
                isConfirmed = true,
                accountName = "My cash",
                receiverName = "Some receiver",
                categoryName = "Cat1:Cat2",
                projectName = "Project1:Project2"
            ),
            {},
            {},
            {}
        )
    }
}

@Preview
@Composable
private fun PreviewShortcutListItemNoLongTest() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ShortcutListItem(
            "Short title",
            null,
            TransactionUiModel.DataUiModel(
                amount = Amount.ExpenseAmount("$-532.12", BigDecimal.ZERO),
                memo = "Some notes for transaction",
                date = TransactionDate.Unknown,
                hasLocation = true,
                hasImages = true,
                isConfirmed = true,
                accountName = "My cash",
                receiverName = "Some receiver",
                categoryName = "Cat1:Cat2",
                projectName = "Project1:Project2"
            ),
            {},
            {},
            {}
        )
    }
}
