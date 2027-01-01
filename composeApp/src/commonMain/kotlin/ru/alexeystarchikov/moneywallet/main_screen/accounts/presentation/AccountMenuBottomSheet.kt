package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_delete_24
import moneywallet.composeapp.generated.resources.baseline_edit_24
import moneywallet.composeapp.generated.resources.baseline_info_outlined_24
import moneywallet.composeapp.generated.resources.baseline_timelapse_24
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.budget_edit
import moneywallet.projection.generated.resources.projection
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetDivider
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetItem
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetSystemSpacer
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountMenuBottomSheet(
    item: State<AccountUiModel?>,
    onDismiss: () -> Unit,
    actions: AccountActions
) {
    val itemValue = item.value ?: return
    fun run(action: (AccountUiModel) -> Unit) {
        action(itemValue)
        onDismiss()
    }

    val modalBottomSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val coroutineScope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = modalBottomSheetState,
        dragHandle = {}
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccountImage(item = itemValue, dbSize = 50)
            Text(
                modifier = Modifier
                    .weight(1f)
                    .padding(10.dp)
                    .padding(start = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                text = "${itemValue.name} [${itemValue.currencyCode}]"
            )
            if (itemValue.details.isNotEmpty())
                Icon(
                    modifier = Modifier
                        .clickable {
                            coroutineScope.launch {
                                modalBottomSheetState.hide()
                                run(actions.onDetails)
                            }
                        }
                        .padding(8.dp),
                    painter = painterResource(Res.drawable.baseline_info_outlined_24),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
        }
        BottomSheetDivider()

        if (itemValue.hasProjection)
            BottomSheetItem(
                icon = Res.drawable.baseline_timelapse_24,
                text = stringResource(moneywallet.projection.generated.resources.Res.string.projection),
                onClick = { run(actions.onProjection) }
            )
        BottomSheetItem(
            icon = Res.drawable.baseline_edit_24,
            text = stringResource(Res.string.budget_edit),
            onClick = { run(actions.onEdit) }
        )
        BottomSheetItem(
            icon = Res.drawable.baseline_delete_24,
            text = stringResource(Res.string.budget_delete),
            onClick = { run(actions.onDelete) }
        )

        BottomSheetSystemSpacer()
    }
}

@Preview
@Composable
private fun PreviewAccountMenuBottomSheet() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountMenuBottomSheet(
            item = remember {
                mutableStateOf(
                    AccountUiModel.GenericAccountUiModel(
                        id = Uuid.new(),
                        name = "Some account",
                        type = AccountType.Loan,
                        balance = AccountBalance.ZERO,
                        details = listOf("1" to "2")
                    )
                )
            },
            onDismiss = {},
            actions = AccountActions(onProjection = {}, onDetails = {}, onEdit = {}, onDelete = {})
        )
    }
}
