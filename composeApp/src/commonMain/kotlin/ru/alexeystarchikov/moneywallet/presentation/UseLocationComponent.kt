package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.UseLocationText
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun UseLocationComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
//            .padding(start = 8.dp)
            .selectable(
                selected = value.value,
                onClick = { onChange(!value.value) },
                role = Role.Switch
            )
            .padding(vertical = 8.dp)
    ) {
        Text(
            modifier = Modifier
                .padding(end = 8.dp)
                .align(Alignment.CenterVertically),
            text = stringResource(Res.string.UseLocationText),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium
        )
        Switch(checked = value.value, onCheckedChange = null)
    }
}

@Preview
@Composable
private fun PreviewUseLocationComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        UseLocationComponent(remember { mutableStateOf(false) }, {})
    }
}
