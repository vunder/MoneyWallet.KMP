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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_edit_state_closed
import moneywallet.composeapp.generated.resources.account_edit_state_open
import org.jetbrains.compose.resources.stringResource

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
            text = stringResource(
                if (value)
                    Res.string.account_edit_state_open
                else
                    Res.string.account_edit_state_closed
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
