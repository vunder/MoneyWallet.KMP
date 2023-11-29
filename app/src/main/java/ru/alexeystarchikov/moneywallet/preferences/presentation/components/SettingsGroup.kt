package ru.alexeystarchikov.moneywallet.preferences.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SettingsGroup(
    icon: @Composable (RowScope.() -> Unit)? = null,
    name: String,
    description: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Row(
            modifier = Modifier.padding(top = 16.dp, start = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            icon?.let {
                it()
                Spacer(modifier = Modifier.width(32.dp))
            }
            Column {
                NameItem(text = name)
                if (!description.isNullOrBlank())
                    ValueItem(text = description)
            }
        }
        Spacer(modifier = Modifier.padding(vertical = 8.dp))

        Surface(
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp)
        ) {
            Column {
                content()
            }
        }
    }
}

@Preview
@Composable
private fun PreviewSettingsGroup() {
    AppTheme {
        SettingsGroup(
            icon = { Icon(Icons.Default.Info, null) },
            name = "Shared transactions",
            content = {
                SettingsText(
                    name = "Some option",
                    state = remember { mutableStateOf("value") },
                    onSave = {})
            }
        )
    }
}

@Preview
@Composable
private fun PreviewSettingsGroupWithDescription() {
    AppTheme {
        SettingsGroup(
            icon = { Icon(Icons.Default.Info, null) },
            name = "Shared transactions",
            description = "Configure shared data settings",
            content = {
                SettingsText(
                    name = "Some option",
                    state = remember { mutableStateOf("value") },
                    onSave = {})
                SettingsSwitch(
                    name = "Some option",
                    state = remember { mutableStateOf(true) },
                    onClick = {})
            }
        )
    }
}

@Preview
@Composable
private fun PreviewSettingsGroupJustText() {
    AppTheme {
        SettingsGroup(
            name = "Shared transactions",
            content = {
                SettingsText(
                    name = "Some option",
                    state = remember { mutableStateOf("value") },
                    onSave = {})
                SettingsSwitch(
                    name = "Some option",
                    state = remember { mutableStateOf(true) },
                    onClick = {})
            }
        )
    }
}
