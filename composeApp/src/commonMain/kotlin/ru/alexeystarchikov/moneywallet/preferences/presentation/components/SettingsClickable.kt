package ru.alexeystarchikov.moneywallet.preferences.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_info_24
import moneywallet.composeapp.generated.resources.baseline_warning_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SettingsClickable(
    icon: @Composable (RowScope.() -> Unit)? = null,
    name: String,
    description: String? = null,
    enabled: Boolean = true,
    nameModifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else .5f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        icon?.let {
            it()
            Spacer(modifier = Modifier.width(32.dp))
        }
        Column(modifier = Modifier.weight(1.0f)) {
            NameItem(text = name, modifier = nameModifier)
            if (!description.isNullOrEmpty())
                ValueItem(text = description)
        }
//            Spacer(modifier = Modifier.weight(1.0f))
//            Icon(
//                painterResource(Res.drawable.baseline_keyboard_arrow_right),
//                tint = MaterialTheme.colorScheme.surfaceTint,
//                contentDescription = null
//            )
    }
}

@Preview
@Composable
private fun PreviewSettingsClickable() {
    AppTheme {
        SettingsClickable(
            icon = { Icon(painterResource(Res.drawable.baseline_info_24), null) },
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
            icon = { Icon(painterResource(Res.drawable.baseline_warning_24), null) },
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

@Preview
@Composable
private fun PreviewSettingsClickableDisabledText() {
    AppTheme {
        SettingsClickable(
            name = "Sign-out",
            enabled = false,
            onClick = {}
        )
    }
}
