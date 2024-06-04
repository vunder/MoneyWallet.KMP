package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.presentation.AccountComponent
import ru.alexeystarchikov.moneywallet.presentation.AmountComponent
import ru.alexeystarchikov.moneywallet.presentation.CategoryComponent
import ru.alexeystarchikov.moneywallet.presentation.ConfirmationComponent
import ru.alexeystarchikov.moneywallet.presentation.ContactComponent
import ru.alexeystarchikov.moneywallet.presentation.MemoComponent
import ru.alexeystarchikov.moneywallet.presentation.ProjectComponent
import ru.alexeystarchikov.moneywallet.presentation.ReceiverComponent
import ru.alexeystarchikov.moneywallet.presentation.TagsComponent
import ru.alexeystarchikov.moneywallet.presentation.UseLocationComponent
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.CategoryData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ProjectData

@Composable
fun TransactionEditParametersContent(
    modifier: Modifier = Modifier,
    date: TransactionDate,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit,
    amountText: String,
    onAmountChangeRequest: () -> Unit,
    category: CategoryData?,
    onCategoryChangeRequest: () -> Unit,
    onCategoryClear: () -> Unit,
    receiver: ReceiverUiModel?,
    onReceiverChangeRequest: () -> Unit,
    onReceiverClear: () -> Unit,
    accountNameText: String,
    accountBalanceText: String,
    onAccountChangeRequest: () -> Unit,
    confirmedValue: State<Boolean>,
    onConfirmedChange: (Boolean) -> Unit,
    useLocation: State<Boolean>,
    onUseLocationChange: (Boolean) -> Unit,
    memoText: String,
    onMemoChange: (String) -> Unit,
    project: ProjectData?,
    onProjectChangeRequest: () -> Unit,
    onProjectClear: () -> Unit,
    contactText: String,
    onContactChange: (String) -> Unit,
    contactSuggestions: ImmutableList<String>,
    onGetContactSuggestions: () -> Unit,
    tags: ImmutableList<String>,
    allTags: ImmutableList<String>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit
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

        Spacer(modifier = Modifier.size(8.dp))

        AmountComponent(amountText = amountText, onClick = onAmountChangeRequest)
        Spacer(modifier = Modifier.size(8.dp))
        CategoryComponent(
            valueText = when (category) {
                is CategoryData.Category -> category.value.fullName
                is CategoryData.Transfer -> "[${category.account.name}]"
                is CategoryData.Splits -> stringResource(id = R.string.SplitText)
                else -> stringResource(id = R.string.EmptyText)
            },
            onClick = onCategoryChangeRequest,
            onClear = onCategoryClear
        )
        Spacer(modifier = Modifier.size(8.dp))
        ReceiverComponent(
            valueText = receiver?.name ?: stringResource(id = R.string.EmptyText),
            onClick = onReceiverChangeRequest,
            onClear = onReceiverClear
        )
        Spacer(modifier = Modifier.size(8.dp))
        AccountComponent(
            accountText = accountNameText,
            balanceText = accountBalanceText,
            onClick = onAccountChangeRequest
        )
//        Spacer(modifier = Modifier.size(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ConfirmationComponent(
                value = confirmedValue,
                onChange = onConfirmedChange,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            UseLocationComponent(
                value = useLocation,
                onChange = onUseLocationChange,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
//        Spacer(modifier = Modifier.size(8.dp))
        MemoComponent(
            value = memoText,
            onChange = onMemoChange,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.size(8.dp))
        ProjectComponent(
            valueText = when (project) {
                is ProjectData.Project -> project.fullName
                is ProjectData.Splits -> stringResource(id = R.string.SplitText)
                else -> stringResource(id = R.string.EmptyText)
            },
            onClick = onProjectChangeRequest,
            onClear = onProjectClear
        )
        Spacer(modifier = Modifier.size(8.dp))
        ContactComponent(
            value = contactText,
            onChange = {
                if (contactText.isEmpty() && it.isNotEmpty() && contactSuggestions.isEmpty())
                    onGetContactSuggestions()
                onContactChange(it)
            },
            modifier = Modifier.fillMaxWidth(),
            suggestions = contactSuggestions
        )
        Spacer(modifier = Modifier.size(8.dp))
        TagsComponent(
            tags = tags,
            allTags = allTags,
            onAddTag = onAddTag,
            onRemoveTag = onRemoveTag,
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
            category = CategoryData.Category(
                CategoryUiModel.ExpenseCategoryUiModel(
                    emptyGuid(), "", "", "Cat1:Cat2"
                )
            ),
            onCategoryChangeRequest = {},
            onCategoryClear = {},
            receiver = ReceiverUiModel.SimpleReceiverUiModel(emptyGuid(), "Some receiver"),
            onReceiverChangeRequest = {},
            onReceiverClear = {},
            accountNameText = "Bank account",
            accountBalanceText = "$45612.12",
            onAccountChangeRequest = {},
            confirmedValue = remember { mutableStateOf(false) },
            onConfirmedChange = {},
            useLocation = remember { mutableStateOf(true) },
            onUseLocationChange = {},
            memoText = "Some memo\nNew line",
            onMemoChange = {},
            project = ProjectData.Project("Home"),
            onProjectChangeRequest = {},
            onProjectClear = {},
            contactText = "John Smith",
            onContactChange = {},
            tags = persistentListOf("Foo", "Boo", "Goo"),
            allTags = persistentListOf(),
            contactSuggestions = emptyList<String>().toImmutableList(),
            onGetContactSuggestions = {},
            onAddTag = {},
            onRemoveTag = {}
        )
    }
}
