package ru.alexeystarchikov.moneywallet.preferences.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_info_24
import moneywallet.composeapp.generated.resources.baseline_warning_24
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SettingsSwitch(
    name: String,
    description: String? = null,
    state: State<Boolean>,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    SettingsSwitchInt(
        name = name,
        description = description,
        state = state,
        enabled = enabled,
        onClick = onClick
    )
}

@Composable
fun SettingsSwitch(
    reserveIconSpace: Boolean,
    name: String,
    description: String? = null,
    state: State<Boolean>,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    if (reserveIconSpace)
        SettingsSwitchInt(
            icon = { EmptyIcon() },
            name = name,
            description = description,
            state = state,
            enabled = enabled,
            onClick = onClick
        )
    else
        SettingsSwitchInt(
            name = name,
            description = description,
            state = state,
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
fun SettingsSwitch(
    iconResId: DrawableResource,
    name: String,
    description: String? = null,
    state: State<Boolean>,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    SettingsSwitchInt(
        icon = {
            Icon(
                painter = painterResource(iconResId),
                contentDescription = null
            )
        },
        name = name,
        description = description,
        state = state,
        enabled = enabled,
        onClick = onClick
    )
}

@Composable
fun SettingsSwitch(
    icon: ImageVector,
    name: String,
    description: String? = null,
    state: State<Boolean>,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    SettingsSwitchInt(
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null
            )
        },
        name = name,
        description = description,
        state = state,
        enabled = enabled,
        onClick = onClick
    )
}

@Composable
private fun SettingsSwitchInt(
    icon: @Composable (RowScope.() -> Unit)? = null,
    name: String,
    description: String? = null,
    state: State<Boolean>,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else .5f)
            .selectable(
                role = Role.Switch,
                selected = state.value,
                onClick = onClick,
                enabled = enabled
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        icon?.let {
            it()
            Spacer(modifier = Modifier.width(32.dp))
        }
        Column(modifier = Modifier.weight(1.0f)) {
            NameItem(text = name)
            description?.let {
                ValueItem(text = it)
            }
        }

        Switch(
            enabled = enabled,
            checked = state.value,
            onCheckedChange = null
        )
    }
}

@Preview
@Composable
private fun PreviewSettingsSwitch() {
    AppTheme {
        SettingsSwitch(
            name = "App about...",
            state = remember { mutableStateOf(false) },
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSettingsSwitchLongText() {
    AppTheme {
        SettingsSwitch(
            name = "Some long test string for switch preference component",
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
            iconResId = Res.drawable.baseline_info_24,
            name = "App about...",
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
            iconResId = Res.drawable.baseline_info_24,
            name = "App about...",
            description = "Check here for app details. And some more text in this long description string",
            state = remember { mutableStateOf(true) },
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSettingsSwitchDisabled() {
    AppTheme {
        SettingsSwitch(
            iconResId = Res.drawable.baseline_warning_24,
            name = "App about...",
            description = "Check here for app details",
            state = remember { mutableStateOf(false) },
            onClick = {},
            enabled = false
        )
    }
}
