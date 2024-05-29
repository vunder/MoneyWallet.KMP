package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import android.widget.Space
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.LongTitleEditComponent
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.ShortTitleEditComponent
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.ShortcutEditPreferencesContent
import ru.alexeystarchikov.moneywallet.presentation.AccountComponent
import ru.alexeystarchikov.moneywallet.presentation.AmountComponent
import ru.alexeystarchikov.moneywallet.presentation.CategoryComponent
import ru.alexeystarchikov.moneywallet.presentation.ConfirmationComponent
import ru.alexeystarchikov.moneywallet.presentation.ContactComponent
import ru.alexeystarchikov.moneywallet.presentation.MemoComponent
import ru.alexeystarchikov.moneywallet.presentation.ProjectComponent
import ru.alexeystarchikov.moneywallet.presentation.ReceiverComponent
import ru.alexeystarchikov.moneywallet.presentation.TagsComponent
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionEditParametersContent(
    modifier: Modifier = Modifier,
    date: TransactionDate,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit,
    amountText: String,
    onAmountChangeRequest: () -> Unit,
    categoryText: String?,
    onCategoryChangeRequest: () -> Unit,
    onCategoryClear: () -> Unit,
    receiverText: String?,
    onReceiverChangeRequest: () -> Unit,
    onReceiverClear: () -> Unit,
    accountNameText: String,
    accountBalanceText: String,
    onAccountChangeRequest: () -> Unit,
    confirmedValue: MutableState<Boolean>,
    memoText: MutableState<String>,
    projectText: String?,
    onProjectChangeRequest: () -> Unit,
    onProjectClear: () -> Unit,
    contactText: MutableState<String>,
    contactSuggestions: ImmutableList<String>,
    onGetContactSuggestions: () -> Unit,
    tags: MutableList<String>,
    allTags: PersistentList<String>
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val c = MaterialTheme.colorScheme.onSurface
            Row(
                modifier = Modifier
                    .focusable(true)
                    .clickable { onDateClick() }
                    .drawBehind {
                        this.drawLine(
                            c,
                            Offset(0f, drawContext.size.height),
                            Offset(drawContext.size.width, drawContext.size.height),
                            strokeWidth = 2.5f
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.DateRange, null)
                Spacer(Modifier.size(2.dp))
                Text(
                    text = date.dateText,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier
                    .focusable(true)
                    .clickable { onTimeClick() }
                    .drawBehind {
                        this.drawLine(
                            c,
                            Offset(0f, drawContext.size.height),
                            Offset(drawContext.size.width, drawContext.size.height),
                            strokeWidth = 2.5f
                        )
                    },

                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.AccessTime, null)
                Spacer(Modifier.size(2.dp))
                Text(
                    text = date.timeText,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.size(16.dp))

        AmountComponent(amountText = amountText, onClick = onAmountChangeRequest)
        Spacer(modifier = Modifier.size(8.dp))
        CategoryComponent(
            valueText = categoryText,
            onClick = onCategoryChangeRequest,
            onClear = onCategoryClear
        )
        Spacer(modifier = Modifier.size(8.dp))
        ReceiverComponent(
            valueText = receiverText,
            onClick = onReceiverChangeRequest,
            onClear = onReceiverClear
        )
        Spacer(modifier = Modifier.size(8.dp))
        AccountComponent(
            accountText = accountNameText,
            balanceText = accountBalanceText,
            onClick = onAccountChangeRequest
        )
//        Spacer(modifier = Modifier.size(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ConfirmationComponent(
                value = confirmedValue.value,
                onChange = { confirmedValue.value = it },
                modifier = Modifier.padding(vertical = 8.dp)
            )
//            UseLocationComponent(
//                value = useLocationValue.value,
//                onChange = { useLocationValue.value = it },
//                modifier = Modifier.padding(vertical = 8.dp)
//            )
        }
//        Spacer(modifier = Modifier.size(12.dp))
        MemoComponent(
            value = memoText.value,
            onChange = { memoText.value = it },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.size(12.dp))
        ProjectComponent(
            valueText = projectText,
            onClick = onProjectChangeRequest,
            onClear = onProjectClear
        )
        Spacer(modifier = Modifier.size(12.dp))
        ContactComponent(
            value = contactText.value,
            onChange = {
                if (contactText.value.isEmpty() && it.isNotEmpty() && contactSuggestions.isEmpty())
                    onGetContactSuggestions()
                contactText.value = it
            },
            modifier = Modifier.fillMaxWidth(),
            suggestions = contactSuggestions
        )
        Spacer(modifier = Modifier.size(8.dp))
        TagsComponent(
            tags = tags,
            allTags = allTags,
            modifier = Modifier.fillMaxWidth()
        )
    }
}


@PreviewLightDark
@Composable
private fun PreviewTransactionEditParametersContent() {
    AppTheme {
        TransactionEditParametersContent(
            date = TransactionDate.Unknown.copy(dateText = "29.05.2024", timeText = "18:55"),
            onDateClick = {},
            onTimeClick = {},
            amountText = "$100.43",
            onAmountChangeRequest = {},
            categoryText = "Cat1:Cat2",
            onCategoryChangeRequest = {},
            onCategoryClear = {},
            receiverText = "Some receiver",
            onReceiverChangeRequest = {},
            onReceiverClear = {},
            accountNameText = "Bank account",
            accountBalanceText = "$45612.12",
            onAccountChangeRequest = {},
            confirmedValue = remember { mutableStateOf(false) },
            memoText = remember { mutableStateOf("Some memo\nNew line") },
            projectText = "Home",
            onProjectChangeRequest = {},
            onProjectClear = {},
            contactText = remember { mutableStateOf("John Smith") },
            tags = remember { mutableListOf("Foo", "Boo", "Goo") },
            allTags = persistentListOf(),
            contactSuggestions = emptyList<String>().toImmutableList(),
            onGetContactSuggestions = {}
        )
    }
}
