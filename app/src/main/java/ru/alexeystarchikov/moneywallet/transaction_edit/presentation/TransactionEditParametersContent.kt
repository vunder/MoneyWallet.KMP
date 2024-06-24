package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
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
    fieldsOrderState: State<List<String>>,
    date: State<TransactionDate>,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit,
    amountText: State<String>,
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
    canChangeUseLocation: State<Boolean>,
    useLocation: State<Boolean>,
    onUseLocationChange: (Boolean) -> Unit,
    memoText: State<String>,
    onMemoChange: (String) -> Unit,
    project: ProjectData?,
    onProjectChangeRequest: () -> Unit,
    onProjectClear: () -> Unit,
    numberText: State<String>,
    onNumberChange: (String) -> Unit,
    onGenerateNumber: () -> Unit,
    contactText: State<String>,
    onContactChange: (String) -> Unit,
    contactSuggestions: State<ImmutableList<String>>,
    onGetContactSuggestions: () -> Unit,
    tags: ImmutableList<String>,
    allTags: ImmutableList<String>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState())
    ) {
        fieldsOrderState.value.forEach { field ->
            when (field) {
                "DatePicker" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DateComponent(date, onDateClick)
                        TimeComponent(date, onTimeClick)
                    }
                }

                "AmountTextBox" -> {
                    AmountComponent(
                        amountText = amountText,
                        onClick = onAmountChangeRequest
                    )
                }

                "CategorySelect" -> {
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
                }

                "ReceiverSelect" -> {
                    ReceiverComponent(
                        valueText = receiver?.name ?: stringResource(id = R.string.EmptyText),
                        onClick = onReceiverChangeRequest,
                        onClear = onReceiverClear
                    )
                }

                "AccountSelect" -> {
                    AccountComponent(
                        accountText = accountNameText,
                        balanceText = accountBalanceText,
                        onClick = onAccountChangeRequest
                    )
                }

                "ConfirmationAndLocation" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ConfirmationComponent(
                            value = confirmedValue,
                            onChange = onConfirmedChange,
//                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        if (canChangeUseLocation.value) {
                            UseLocationComponent(
                                value = useLocation,
                                onChange = onUseLocationChange,
//                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                "MemoEdit" -> {
                    MemoComponent(
                        value = memoText,
                        onChange = onMemoChange,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                "ProjectSelect" -> {
                    ProjectComponent(
                        valueText = when (project) {
                            is ProjectData.Project -> project.fullName
                            is ProjectData.Splits -> stringResource(id = R.string.SplitText)
                            else -> stringResource(id = R.string.EmptyText)
                        },
                        onClick = onProjectChangeRequest,
                        onClear = onProjectClear
                    )
                }

                "NumberEdit" -> {
                    NumberComponent(
                        modifier = Modifier.fillMaxWidth(),
                        value = numberText,
                        onChange = onNumberChange,
                        onGenerate = onGenerateNumber
                    )
                }

                "ContactEdit" -> {
                    ContactComponent(
                        value = contactText,
                        onChange = {
                            if (contactText.value.isEmpty() && it.isNotEmpty() && contactSuggestions.value.isEmpty())
                                onGetContactSuggestions()
                            onContactChange(it)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        suggestions = contactSuggestions
                    )
                }

                "TagsEdit" -> {
                    TagsComponent(
                        tags = tags,
                        allTags = allTags,
                        onAddTag = onAddTag,
                        onRemoveTag = onRemoveTag,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(modifier = Modifier.size(8.dp))
        }
        Spacer(modifier = Modifier.size(110.dp))
    }
}


@PreviewLightDark
@Composable
private fun PreviewTransactionEditParametersContent() {
    AppTheme {
        TransactionEditParametersContent(
            fieldsOrderState = remember { mutableStateOf(emptyList()) },
            date = remember {
                mutableStateOf(
                    TransactionDate.Unknown.copy(
                        dateText = "29.05.2024",
                        timeText = "18:55"
                    )
                )
            },
            onDateClick = {},
            onTimeClick = {},
            amountText = remember { mutableStateOf("$100.43") },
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
            canChangeUseLocation = remember { mutableStateOf(true) },
            useLocation = remember { mutableStateOf(true) },
            onUseLocationChange = {},
            memoText = remember { mutableStateOf("Some memo\nNew line") },
            onMemoChange = {},
            project = ProjectData.Project("Home"),
            onProjectChangeRequest = {},
            onProjectClear = {},
            numberText = remember { mutableStateOf("123") },
            onNumberChange = {},
            onGenerateNumber = {},
            contactText = remember { mutableStateOf("John Smith") },
            onContactChange = {},
            tags = persistentListOf("Foo", "Boo", "Goo"),
            allTags = persistentListOf(),
            contactSuggestions = remember { mutableStateOf(persistentListOf()) },
            onGetContactSuggestions = {},
            onAddTag = {},
            onRemoveTag = {}
        )
    }
}
