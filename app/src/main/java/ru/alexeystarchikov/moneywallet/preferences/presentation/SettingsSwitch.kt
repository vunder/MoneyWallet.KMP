package ru.alexeystarchikov.moneywallet.preferences.presentation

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SettingsSwitch(
    icon: @Composable (RowScope.() -> Unit)? = null,
    text: String,
    description: String? = null,
    state: State<Boolean>,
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
                    Spacer(modifier = Modifier.width(16.dp))
                }
                Column {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Start,
                        overflow = TextOverflow.Ellipsis,
                    )
                    description?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = .5f)
                            ),
                            textAlign = TextAlign.Start,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1.0f))
            Switch(
                checked = state.value,
                onCheckedChange = { onClick() }
            )
        }
    }
}

@Preview
@Composable
private fun PreviewSettingsSwitch() {
    AppTheme {
        SettingsSwitch(
            text = "App about...",
            state = remember { mutableStateOf(false) },
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSettingsSwitchWithIcon() {
    AppTheme {
        SettingsSwitch(
            icon = { Icon(Icons.Default.Info, null) },
            text = "App about...",
            state = remember { mutableStateOf(true) },
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSettingsSwitchWithDescription() {
    AppTheme {
        SettingsSwitch(
            icon = { Icon(Icons.Default.Info, null) },
            text = "App about...",
            description = "Check here for app details",
            state = remember { mutableStateOf(true) },
            onClick = {}
        )
    }
}