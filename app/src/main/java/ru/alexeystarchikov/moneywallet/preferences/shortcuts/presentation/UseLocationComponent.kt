package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun UseLocationComponent(
    value: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
//            .padding(start = 8.dp)
            .selectable(
                selected = value,
                onClick = { onChange(!value) },
                role = Role.Switch
            )
    ) {
        Text(
            modifier = Modifier
                .padding(end = 4.dp)
                .align(Alignment.CenterVertically),
            text = stringResource(id = R.string.UseLocationText),
            style = MaterialTheme.typography.bodyMedium
        )
        Switch(checked = value, onCheckedChange = null)
    }
}

@Preview
@Composable
private fun PreviewUseLocationComponent() {
    AppTheme {
        UseLocationComponent(false, {})
    }
}
