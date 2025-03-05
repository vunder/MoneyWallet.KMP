package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R

@Composable
fun AccountOpenComponent(
    modifier: Modifier = Modifier,
    value: Boolean,
    onValueChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .selectable(
                role = Role.Switch,
                selected = value,
                onClick = { onValueChange(!value) }
            )
            .then(modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Switch(checked = value, onCheckedChange = null)
        Spacer(Modifier.size(8.dp))
        Text(
            text = stringResource(id = if (value) R.string.account_edit_state_open else R.string.account_edit_state_closed),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
