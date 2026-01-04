package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_group_delete_title
import moneywallet.composeapp.generated.resources.account_group_edit_title
import moneywallet.composeapp.generated.resources.baseline_delete_24
import moneywallet.composeapp.generated.resources.baseline_edit_24
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun GroupHeader(
    modifier: Modifier = Modifier,
    name: String,
    balance: String,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    Row(
        modifier = modifier.background(MaterialTheme.colorScheme.primary).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onEditClick) {
            Icon(
                painterResource(Res.drawable.baseline_edit_24),
                contentDescription = stringResource(Res.string.account_group_edit_title),
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = name,
                fontSize = 26.sp,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                text = balance,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
        IconButton(onClick = onDeleteClick) {
            Icon(
                painterResource(Res.drawable.baseline_delete_24),
                contentDescription = stringResource(Res.string.account_group_delete_title),
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Preview
@Composable
private fun PreviewGroupHeader() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        GroupHeader(
            name = "Some goup",
            balance = "$123 456.789",
            onEditClick = {},
            onDeleteClick = {}
        )
    }
}
