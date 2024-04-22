package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountMenuBottomSheet(
    item: AccountUiModel,
    onDismiss: () -> Unit,
    onProjectionClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onDetailsClick: () -> Unit
) {
    val modalBottomSheetState = rememberModalBottomSheetState()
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
            AccountImage(item = item, dbSize = 50)
            Text(
                modifier = Modifier
                    .weight(1f)
                    .padding(10.dp)
                    .padding(start = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                text = "${item.name} [${item.currencyCode}]"
            )
            if (item.details.isNotEmpty())
                Icon(
                    modifier = Modifier
                        .clickable {
                            coroutineScope.launch {
                                modalBottomSheetState.hide()
                                onDetailsClick()
                            }
                        }
                        .padding(8.dp),
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 8.dp),
            thickness = 2.dp
        )
        Spacer(Modifier.size(6.dp))
        if (item.hasProjection)
            BottomSheetItem(
                text = stringResource(id = R.string.account_details_projection),
                icon = Icons.Default.Timelapse,
                onClick = onProjectionClick
            )
        BottomSheetItem(
            text = stringResource(id = R.string.budget_edit),
            icon = Icons.Default.Edit,
            onClick = onEditClick
        )
        BottomSheetItem(
            text = stringResource(id = R.string.budget_delete),
            icon = Icons.Default.Delete,
            onClick = onDeleteClick
        )
        Spacer(Modifier.size(8.dp))
    }
}


@Composable
fun BottomSheetItem(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null)
        Spacer(Modifier.size(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewAccountMenuBottomSheet() {
    AppTheme {
        AccountMenuBottomSheet(
            item = AccountUiModel.GenericAccountUiModel(
                id = UUID.randomUUID(),
                name = "Some account",
                type = AccountType.Loan,
                balance = AccountBalance.ZERO,
                currencyCode = "USD",
                details = emptyList()
            ),
            onDismiss = {},
            onProjectionClick = {},
            onEditClick = {},
            onDeleteClick = {},
            onDetailsClick = {}
        )
    }
}
