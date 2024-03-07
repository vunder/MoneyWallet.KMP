package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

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
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ShortcutEditPreferencesContent(
    shortTitleText: MutableState<String>,
    longTitleText: MutableState<String>,
    amountText: MutableState<String>,
    onAmountChangeRequest: () -> Unit,
    categoryText: MutableState<String>,
    onCategoryChangeRequest: () -> Unit,
    onCategoryClear: () -> Unit,
    receiverText: MutableState<String>,
    onReceiverChangeRequest: () -> Unit,
    onReceiverClear: () -> Unit,
    accountNameText: MutableState<String>,
    accountBalanceText: MutableState<String>,
    onAccountChangeRequest: () -> Unit,
    confirmedValue: MutableState<Boolean>,
    useLocationValue: MutableState<Boolean>,
    memoText: MutableState<String>,
    projectText: MutableState<String>,
    onProjectChangeRequest: () -> Unit,
    onProjectClear: () -> Unit,
    contactText: MutableState<String>,
    tags: MutableList<String>,
    allTags: State<List<String>>
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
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

        AmountComponent(amountText = amountText.value, onClick = onAmountChangeRequest)
        Spacer(modifier = Modifier.size(8.dp))
        CategoryComponent(
            valueText = categoryText.value,
            onClick = onCategoryChangeRequest,
            onClear = onCategoryClear
        )
        Spacer(modifier = Modifier.size(8.dp))
        ReceiverComponent(
            valueText = receiverText.value,
            onClick = onReceiverChangeRequest,
            onClear = onReceiverClear
        )
        Spacer(modifier = Modifier.size(8.dp))
        AccountComponent(
            accountText = accountNameText.value,
            balanceText = accountBalanceText.value,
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
            UseLocationComponent(
                value = useLocationValue.value,
                onChange = { useLocationValue.value = it },
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
//        Spacer(modifier = Modifier.size(12.dp))
        MemoComponent(
            value = memoText.value,
            onChange = { memoText.value = it },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.size(12.dp))
        ProjectComponent(
            valueText = projectText.value,
            onClick = onProjectChangeRequest,
            onClear = onProjectClear
        )
        Spacer(modifier = Modifier.size(12.dp))
        ContactComponent(
            value = contactText.value,
            onChange = { contactText.value = it },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.size(8.dp))
        TagsComponent(
            tags = tags,
            allTags = allTags.value,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewShortcutEditPreferencesContent() {
    AppTheme {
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
            accountNameText = remember { mutableStateOf("Bank account") },
            accountBalanceText = remember { mutableStateOf("$45612.12") },
            onAccountChangeRequest = {},
            confirmedValue = remember { mutableStateOf(false) },
            useLocationValue = remember { mutableStateOf(true) },
            memoText = remember { mutableStateOf("Some memo\nNew line") },
            projectText = remember { mutableStateOf("Home") },
            onProjectChangeRequest = {},
            onProjectClear = {},
            contactText = remember { mutableStateOf("John Smith") },
            tags = remember { mutableListOf("Foo", "Boo", "Goo") },
            allTags = remember { mutableStateOf(emptyList()) }
        )
    }
}
