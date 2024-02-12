package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyBottomSheet(
    currency: CurrencyModel,
    onDismiss: () -> Unit,
    onRefreshRate: (CurrencyModel) -> Unit,
    onEdit: (CurrencyModel) -> Unit,
    onDelete: (CurrencyModel) -> Unit,
    onSetAsPrimary: (CurrencyModel) -> Unit
) {
    val modalBottomSheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = { onDismiss() },
        sheetState = modalBottomSheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Text(
            modifier = Modifier
                .padding(10.dp)
                .padding(start = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            text = "${currency.name} [${currency.isoCode}, ${currency.suffix}]"
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
            thickness = 2.dp
        )

        if (!currency.isMain)
            MenuItemWithIcon(
                icon = Icons.Default.Refresh,
                text = stringResource(id = R.string.currency_refresh_rate),
                onClick = {
                    scope.launch {
                        modalBottomSheetState.hide()
                        onRefreshRate(currency)
                        onDismiss()
                    }
                }
            )

        MenuItemWithIcon(
            icon = Icons.Default.Edit,
            text = stringResource(id = R.string.currency_edit),
            onClick = {
                scope.launch {
                    modalBottomSheetState.hide()
                    onEdit(currency)
                    onDismiss()
                }
            }
        )

        MenuItemWithIcon(
            icon = Icons.Default.Delete,
            text = stringResource(id = R.string.currency_delete),
            onClick = {
                scope.launch {
                    modalBottomSheetState.hide()
                    onDelete(currency)
                    onDismiss()
                }
            }
        )

        if (!currency.isMain)
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        scope.launch {
                            modalBottomSheetState.hide()
                            onSetAsPrimary(currency)
                            onDismiss()
                        }
                    }
                    .padding(12.dp),
                text = stringResource(id = R.string.currency_set_as_current),
                style = MaterialTheme.typography.bodyMedium
            )
    }
}

@Composable
private fun MenuItemWithIcon(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Icon(icon, contentDescription = null)
        Text(
            modifier = Modifier.padding(start = 8.dp),
            text = text,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
