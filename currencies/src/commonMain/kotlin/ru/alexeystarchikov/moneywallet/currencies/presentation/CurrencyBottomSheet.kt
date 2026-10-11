package ru.alexeystarchikov.moneywallet.currencies.presentation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import moneywallet.currencies.generated.resources.Res
import moneywallet.currencies.generated.resources.baseline_anchor_24
import moneywallet.currencies.generated.resources.baseline_delete_24
import moneywallet.currencies.generated.resources.baseline_edit_24
import moneywallet.currencies.generated.resources.baseline_refresh_24
import moneywallet.currencies.generated.resources.currency_delete
import moneywallet.currencies.generated.resources.currency_edit
import moneywallet.currencies.generated.resources.currency_refresh_rate
import moneywallet.currencies.generated.resources.currency_set_as_current
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyModel
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetDivider
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetItem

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
    val modalBottomSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = { onDismiss() },
        sheetState = modalBottomSheetState,
        dragHandle = { }
    ) {
        Text(
            modifier = Modifier
                .padding(16.dp)
                .padding(start = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            text = "${currency.name} [${currency.isoCode}, ${currency.suffix}]",
            style = MaterialTheme.typography.bodyLarge
        )

        BottomSheetDivider()

        if (!currency.isMain)
            BottomSheetItem(
                icon = Res.drawable.baseline_refresh_24,
                text = stringResource(Res.string.currency_refresh_rate),
                onClick = {
                    scope.launch {
                        modalBottomSheetState.hide()
                        onRefreshRate(currency)
                        onDismiss()
                    }
                }
            )

        BottomSheetItem(
            icon = Res.drawable.baseline_edit_24,
            text = stringResource(Res.string.currency_edit),
            onClick = {
                scope.launch {
                    modalBottomSheetState.hide()
                    onEdit(currency)
                    onDismiss()
                }
            }
        )

        BottomSheetItem(
            icon = Res.drawable.baseline_delete_24,
            text = stringResource(Res.string.currency_delete),
            onClick = {
                scope.launch {
                    modalBottomSheetState.hide()
                    onDelete(currency)
                    onDismiss()
                }
            }
        )

        if (!currency.isMain)
            BottomSheetItem(
                icon = Res.drawable.baseline_anchor_24,
                onClick = {
                    scope.launch {
                        modalBottomSheetState.hide()
                        onSetAsPrimary(currency)
                        onDismiss()
                    }
                },
                text = stringResource(Res.string.currency_set_as_current)
            )

        Spacer(Modifier.size(16.dp))
    }
}
