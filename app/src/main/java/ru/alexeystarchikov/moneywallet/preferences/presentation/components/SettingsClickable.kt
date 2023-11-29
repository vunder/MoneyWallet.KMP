package ru.alexeystarchikov.moneywallet.preferences.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SettingsClickable(
    icon: @Composable (RowScope.() -> Unit)? = null,
    name: String,
    description: String? = null,
    onClick: () -> Unit
) {
    Surface(
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                icon?.let {
                    it()
                    Spacer(modifier = Modifier.width(32.dp))
                }
                Column {
                    NameItem(text = name)
                    description?.let {
                        ValueItem(text = it)
                    }
                }
            }
//            Spacer(modifier = Modifier.weight(1.0f))
//            Icon(
//                Icons.Rounded.KeyboardArrowRight,
//                tint = MaterialTheme.colorScheme.surfaceTint,
//                contentDescription = null
//            )
        }
    }
}

@Preview
@Composable
private fun PreviewSettingsClickable() {
    AppTheme {
        SettingsClickable(
            icon = { Icon(Icons.Default.Info, null) },
            name = "App about...",
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSettingsClickableWithDescription() {
    AppTheme {
        SettingsClickable(
            icon = { Icon(Icons.Default.Info, null) },
            name = "App about...",
            description = "Check here for app details",
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSettingsClickableJustText() {
    AppTheme {
        SettingsClickable(
            name = "Sign-out",
            onClick = {}
        )
    }
}
