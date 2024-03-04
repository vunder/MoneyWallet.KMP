package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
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
        ReceiverComponent(valueText = "", onClick = { /*TODO*/ }, onClear = { /*TODO*/ })
        AccountComponent(accountText = "", balanceText = "", onClick = { /*TODO*/ })
    }
}

@Preview
@Composable
private fun PreviewShortcutEditPreferencesContent() {
    AppTheme {
        ShortcutEditPreferencesContent(
            remember { mutableStateOf("short") },
            remember { mutableStateOf("long long long") }
        )
    }
}
