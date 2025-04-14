package ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.recurring_business_days_only
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun BusinessDaysOnlyComponent(
    modifier: Modifier = Modifier,
    value: State<Boolean>,
    onValueChange: (Boolean) -> Unit
) {
    val v = value.value
    Row(
        modifier = Modifier
            .selectable(
                role = Role.Switch,
                selected = v,
                onClick = { onValueChange(!v) }
            )
            .then(modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(Res.string.recurring_business_days_only),
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(checked = v, onCheckedChange = null)
    }
}

//@PreviewLightDark
@Preview
@Composable
private fun PreviewBusinessDaysOnlyComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme(), useDynamicColor = true) {
        BusinessDaysOnlyComponent(
            value = remember { mutableStateOf(true) },
            onValueChange = {}
        )
    }
}