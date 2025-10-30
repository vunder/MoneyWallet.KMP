package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.EmptyText
import moneywallet.composeapp.generated.resources.ReceiverText
import moneywallet.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ReceiverComponent(
    value: State<String?>,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val valueText = value.value ?: stringResource(Res.string.EmptyText)
    Column(modifier = modifier) {
        Text(
            modifier = Modifier.padding(start = 4.dp),
            text = stringResource(Res.string.ReceiverText),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Light
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Button(
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    contentColor = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(
                        alpha = 80 / 255f
                    )
                ),
                onClick = onClick
            ) {
                Text(
                    text = valueText,
                    textAlign = TextAlign.Start,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth(),
                    softWrap = false
                )
            }
            IconButton(onClick = onClear, colors = IconButtonDefaults.iconButtonColors()) {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewReceiverComponent() {
    AppTheme {
        ReceiverComponent(remember { mutableStateOf("something") }, {}, {})
    }
}

@Preview
@Composable
private fun PreviewEmptyReceiverComponent() {
    AppTheme {
        ReceiverComponent(remember { mutableStateOf(null) }, {}, {})
    }
}
