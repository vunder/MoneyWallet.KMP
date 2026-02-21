package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.persistentListOf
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

@Composable
fun ShortcutEditPreferencesContent(
    modifier: Modifier = Modifier,
    shortTitleText: MutableState<String>,
    longTitleText: MutableState<String>,
    amountText: State<String>,
    onAmountChangeRequest: () -> Unit,
    categoryText: State<String?>,
    onCategoryChangeRequest: () -> Unit,
    onCategoryClear: () -> Unit,
    receiverText: State<String?>,
    onReceiverChangeRequest: () -> Unit,
    onReceiverClear: () -> Unit,
    accountNameText: String,
    accountBalanceText: String,
    onAccountChangeRequest: () -> Unit,
    confirmedValue: MutableState<Boolean>,
    memoText: MutableState<String>,
    projectText: State<String?>,
    onProjectChangeRequest: () -> Unit,
    onProjectClear: () -> Unit,
    contactText: MutableState<String>,
    contactSuggestions: State<ImmutableList<String>>,
    onGetContactSuggestions: () -> Unit,
    tags: ImmutableList<String>,
    allTags: ImmutableList<String>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        ShortTitleEditComponent(
            value = shortTitleText.value,
            onChange = { shortTitleText.value = it },
            modifier = Modifier.fillMaxWidth()
        )
        LongTitleEditComponent(
            value = longTitleText.value,
            onChange = { longTitleText.value = it },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.size(8.dp))

        AmountComponent(
            amountText = amountText,
            onClick = {
                focusManager.clearFocus()
                onAmountChangeRequest()
            }
        )
        Spacer(modifier = Modifier.size(8.dp))
        CategoryComponent(
            valueText = categoryText,
            onClick = {
                focusManager.clearFocus()
                onCategoryChangeRequest()
            },
            onClear = {
                focusManager.clearFocus()
                onCategoryClear()
            }
        )
        Spacer(modifier = Modifier.size(8.dp))
        ReceiverComponent(
            value = receiverText,
            onClick = {
                focusManager.clearFocus()
                onReceiverChangeRequest()
            },
            onClear = {
                focusManager.clearFocus()
                onReceiverClear()
            }
        )
        Spacer(modifier = Modifier.size(8.dp))
        AccountComponent(
            accountText = accountNameText,
            balanceText = accountBalanceText,
            onClick = {
                focusManager.clearFocus()
                onAccountChangeRequest()
            }
        )
//        Spacer(modifier = Modifier.size(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ConfirmationComponent(
                value = confirmedValue,
                onChange = {
                    focusManager.clearFocus()
                    confirmedValue.value = it
                },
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
            value = memoText,
            onChange = { memoText.value = it },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.size(12.dp))
        ProjectComponent(
            valueText = projectText,
            onClick = {
                focusManager.clearFocus()
                onProjectChangeRequest()
            },
            onClear = {
                focusManager.clearFocus()
                onProjectClear()
            }
        )
        Spacer(modifier = Modifier.size(12.dp))
        ContactComponent(
            value = contactText,
            onChange = {
                if (contactText.value.isEmpty() && it.isNotEmpty() && contactSuggestions.value.isEmpty())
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
            onAddTag = onAddTag,
            onRemoveTag = onRemoveTag,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PreviewShortcutEditPreferencesContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ShortcutEditPreferencesContent(
            shortTitleText = remember { mutableStateOf("Short") },
            longTitleText = remember { mutableStateOf("Long long long") },
            amountText = remember { mutableStateOf("$100.43") },
            onAmountChangeRequest = {},
            categoryText = remember { mutableStateOf("Cat1:Cat2") },
            onCategoryChangeRequest = {},
            onCategoryClear = {},
            receiverText = remember { mutableStateOf("Some receiver") },
            onReceiverChangeRequest = {},
            onReceiverClear = {},
            accountNameText = "Bank account",
            accountBalanceText = "$45612.12",
            onAccountChangeRequest = {},
            confirmedValue = remember { mutableStateOf(false) },
            memoText = remember { mutableStateOf("Some memo\nNew line") },
            projectText = remember { mutableStateOf("Home") },
            onProjectChangeRequest = {},
            onProjectClear = {},
            contactText = remember { mutableStateOf("John Smith") },
            tags = persistentListOf("Foo", "Boo", "Goo"),
            allTags = persistentListOf(),
            onAddTag = {},
            onRemoveTag = {},
            contactSuggestions = remember { mutableStateOf(persistentListOf()) },
            onGetContactSuggestions = {}
        )
    }
}
