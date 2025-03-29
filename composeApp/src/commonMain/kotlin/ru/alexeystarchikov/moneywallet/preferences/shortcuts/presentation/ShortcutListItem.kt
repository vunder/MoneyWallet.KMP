package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MyLocation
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.ic_arrow_expense_24dp
import moneywallet.composeapp.generated.resources.ic_arrow_income_24dp
import moneywallet.composeapp.generated.resources.ic_arrow_transfer_24dp
import moneywallet.composeapp.generated.resources.ic_confirmed_black_24dp
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShortcutListItem(
    shortText: String,
    longText: String,
    model: TransactionUiModel.DataUiModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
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
                    Text(
                        style = MaterialTheme.typography.bodyMedium,
                        text = longText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Filled.Delete, null)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                // Icons
                ConstraintLayout(
                    modifier = Modifier
                        .padding(top = 2.dp, end = 2.dp, start = 0.dp)
                        .align(Alignment.CenterVertically)
                ) {
                    val (transactionIcon, locationIcon, imagesIcon, confirmationIcon) = createRefs()
                    //Income or Expense
                    DrawableResource(
                        modifier = Modifier
                            .size(14.dp)
                            .constrainAs(transactionIcon) {
                                bottom.linkTo(parent.bottom, margin = 10.dp)
                                end.linkTo(parent.end, margin = 4.dp)
                                start.linkTo(parent.start, margin = 4.dp)
                                top.linkTo(parent.top, margin = 10.dp)
                            },
                        drawableRes = when (model.amount) {
                            is Amount.TransferAmount -> Res.drawable.ic_arrow_transfer_24dp
                            is Amount.IncomeAmount -> Res.drawable.ic_arrow_income_24dp
                            else -> Res.drawable.ic_arrow_expense_24dp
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
                                .constrainAs(locationIcon) {
                                    bottom.linkTo(parent.bottom, margin = 5.dp)
                                    start.linkTo(parent.start)
                                },
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null
                        )
                    //Images
                    if (model.hasImages)
                        Icon(
                            modifier = Modifier
                                .size(10.dp)
                                .constrainAs(imagesIcon) {
                                    top.linkTo(parent.top, margin = 1.dp)
                                    start.linkTo(parent.start)
                                },
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = null
                        )
                    //Confirmation
                    if (model.isConfirmed)
                        DrawableResource(
                            modifier = Modifier
                                .size(10.dp)
                                .constrainAs(confirmationIcon) {
                                    bottom.linkTo(parent.bottom, margin = 8.dp)
                                    end.linkTo(parent.end)
                                },
                            drawableRes = Res.drawable.ic_confirmed_black_24dp,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                }
                // Data
                Column(modifier = Modifier.weight(1f)) {
                    if (!model.categoryName.isNullOrEmpty())
                        Text(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            text = model.categoryName
                        )
                    if (!model.receiverName.isNullOrEmpty())
                        Text(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            text = model.receiverName
                        )
                    if (!model.projectName.isNullOrEmpty())
                        Text(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            text = model.projectName
                        )
                    if (!model.memo.isNullOrEmpty())
                        Text(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 10.sp,
                            text = model.memo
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
