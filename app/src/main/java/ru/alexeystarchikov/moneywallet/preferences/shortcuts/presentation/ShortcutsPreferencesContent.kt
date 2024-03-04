package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.hilt.navigation.compose.hiltViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.preferences.ShortcutEditActivity
import ru.alexeystarchikov.moneywallet.preferences.ShortcutsHelper
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutsViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutData
import ru.alexeystarchikov.moneywallet.presentation.ui.extentions.DrawableResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ShortcutsPreferencesContent() {
    val viewmodel = hiltViewModel<ShortcutsViewModel>()
    val shortcuts by viewmodel.shortcuts().collectAsState(initial = emptyList())
    var itemToRemove by remember { mutableStateOf<ShortcutData?>(null) }
    val localContext = LocalContext.current

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                localContext.startActivity(Intent(localContext, ShortcutEditActivity::class.java))
            }) {
                Icon(Icons.Default.Add, null)
            }
        }
    ) { innerPaddings ->
        if (itemToRemove != null) {
            RemoveShortcutDialog(
                shortcutName = itemToRemove!!.shortText,
                onDismiss = { itemToRemove = null },
                onSubmit = { viewmodel.removeShortcut(itemToRemove!!.id) }
            )
        }

        LazyColumn(modifier = Modifier
            .padding(innerPaddings)
            .fillMaxWidth()) {
            items(items = shortcuts, key = { it.id }) {
                ShortcutListItem(
                    shortText = it.shortText,
                    longText = it.longText,
                    model = it.transaction,
                    onClick = {
                        val data = viewmodel.getData(it.id)
                        if (data != null) {
                            val intent = Intent(localContext, ShortcutEditActivity::class.java)
                            ShortcutsHelper.setData(intent, data.transaction, data.tags)
                            ShortcutsHelper.setId(intent, it.id)
                            ShortcutsHelper.setShortTitle(intent, it.shortText)
                            ShortcutsHelper.setLongTitle(intent, it.longText)
                            localContext.startActivity(intent)
                        }
                    },
                    onLongClick = { viewmodel.pinShortcut(it.id) },
                    onDeleteClick = { itemToRemove = it }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShortcutListItem(
    shortText: String,
    longText: String,
    model: TransactionUiModel,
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
                        drawableResId = when (model.amount) {
                            is Amount.TransferAmount -> R.drawable.ic_arrow_transfer_24dp
                            is Amount.IncomeAmount -> R.drawable.ic_arrow_income_24dp
                            else -> R.drawable.ic_arrow_expense_24dp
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
                            drawableResId = R.drawable.ic_confirmed_black_24dp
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
    AppTheme {
        ShortcutListItem(
            "Short title",
            "Long shortcut title",
            TransactionUiModel(
                amount = Amount.ExpenseAmount("$-532.12"),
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
