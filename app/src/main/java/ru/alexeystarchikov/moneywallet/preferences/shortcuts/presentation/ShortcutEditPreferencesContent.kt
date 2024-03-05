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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ShortcutEditPreferencesContent(
    shortTitleText: MutableState<String>,
    longTitleText: MutableState<String>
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

        AmountComponent(amountText = "$100.43", onClick = { /*TODO*/ })
        Spacer(modifier = Modifier.size(8.dp))
        CategoryComponent(valueText = "", onClick = { /*TODO*/ }, onClear = { /*TODO*/ })
        Spacer(modifier = Modifier.size(8.dp))
        ReceiverComponent(valueText = "", onClick = { /*TODO*/ }, onClear = { /*TODO*/ })
        Spacer(modifier = Modifier.size(8.dp))
        AccountComponent(accountText = "", balanceText = "", onClick = { /*TODO*/ })
//        Spacer(modifier = Modifier.size(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ConfirmationComponent(
                value = false,
                onChange = { /*TODO*/ },
                modifier = Modifier.padding(vertical = 8.dp)
            )
            UseLocationComponent(
                value = false,
                onChange = { /*TODO*/ },
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
//        Spacer(modifier = Modifier.size(12.dp))
        MemoComponent(
            value = "",
            onChange = { /*TODO*/ },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.size(12.dp))
        ProjectComponent(valueText = "", onClick = { /*TODO*/ }, onClear = { /*TODO*/ })
        Spacer(modifier = Modifier.size(12.dp))
        ContactComponent(value = "", onChange = { /*TODO*/ }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.size(8.dp))
        TagsComponent(tags = emptyList(), allTags = emptyList(), modifier = Modifier.fillMaxWidth())
    }
}

@PreviewLightDark
@Composable
private fun PreviewShortcutEditPreferencesContent() {
    AppTheme {
        ShortcutEditPreferencesContent(
            remember { mutableStateOf("Short") },
            remember { mutableStateOf("Long long long") }
        )
    }
}
