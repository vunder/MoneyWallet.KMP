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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.AccountComponent
import ru.alexeystarchikov.moneywallet.presentation.AmountComponent
import ru.alexeystarchikov.moneywallet.presentation.ConfirmationComponent
import ru.alexeystarchikov.moneywallet.presentation.ContactComponent
import ru.alexeystarchikov.moneywallet.presentation.MemoComponent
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
    isRecurring: Boolean,
    date: State<TransactionDate>,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit,
    amountText: State<String>,
    onAmountChangeRequest: () -> Unit,
    category: State<CategoryData?>,
    onCategoryChangeRequest: () -> Unit,
    onCategoryClear: () -> Unit,
    receiver: State<String?>,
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
    project: State<ProjectData?>,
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
    val focusManager = LocalFocusManager.current
    Column(
        modifier = modifier.verticalScroll(rememberScrollState())
    ) {
        fieldsOrderState.value
            .forEach { field ->
                when (field) {
                    "DatePicker" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DateComponent(date) {
                                focusManager.clearFocus()
                                onDateClick()
                            }
                            TimeComponent(date) {
                                focusManager.clearFocus()
                                onTimeClick()
                            }
                        }
                    }

                    "AmountTextBox" -> {
                        AmountComponent(
                            amountText = amountText,
                            onClick = {
                                focusManager.clearFocus()
                                onAmountChangeRequest()
                            }
                        )
                    }

                    "CategorySelect" -> {
                        TransactionCategoryComponent(
                            modifier = Modifier.fillMaxWidth(),
                            value = category,
                            onClick = {
                                focusManager.clearFocus()
                                onCategoryChangeRequest()
                            },
                            onClear = {
                                focusManager.clearFocus()
                                onCategoryClear()
                            }
                        )
                    }

                    "ReceiverSelect" -> {
                        ReceiverComponent(
                            value = receiver,
                            onClick = {
                                focusManager.clearFocus()
                                onReceiverChangeRequest()
                            },
                            onClear = {
                                focusManager.clearFocus()
                                onReceiverClear()
                            }
                        )
                    }

                    "AccountSelect" -> {
                        AccountComponent(
                            accountText = accountNameText,
                            balanceText = accountBalanceText,
                            onClick = {
                                focusManager.clearFocus()
                                onAccountChangeRequest()
                            }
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
                                onChange = {
                                    focusManager.clearFocus()
                                    onConfirmedChange(it)
                                },
//                            modifier = Modifier.padding(vertical = 8.dp)
                            )
                            if (canChangeUseLocation.value && !isRecurring) {
                                UseLocationComponent(
                                    value = useLocation,
                                    onChange = {
                                        focusManager.clearFocus()
                                        onUseLocationChange(it)
                                    }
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
                        TransactionProjectComponent(
                            modifier = Modifier.fillMaxWidth(),
                            value = project,
                            onClick = {
                                focusManager.clearFocus()
                                onProjectChangeRequest()
                            },
                            onClear = {
                                focusManager.clearFocus()
                                onProjectClear()
                            }
                        )
                    }

                    "NumberEdit" -> {
                        NumberComponent(
                            modifier = Modifier.fillMaxWidth(),
                            value = numberText,
                            onChange = onNumberChange,
                            onGenerate = {
                                focusManager.clearFocus()
                                onGenerateNumber()
                            }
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

@Preview
@Composable
private fun PreviewTransactionEditParametersContent() {
    AppTheme {
        TransactionEditParametersContent(
            fieldsOrderState = remember { mutableStateOf(emptyList()) },
            isRecurring = false,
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
            category = remember {
                mutableStateOf(
                    CategoryData.Category(
                        CategoryUiModel.ExpenseCategoryUiModel(
                            emptyGuid(), "", "", "Cat1:Cat2"
                        )
                    )
                )
            },
            onCategoryChangeRequest = {},
            onCategoryClear = {},
            receiver = remember { mutableStateOf("Some receiver") },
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
            project = remember { mutableStateOf(ProjectData.Project("Home")) },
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
