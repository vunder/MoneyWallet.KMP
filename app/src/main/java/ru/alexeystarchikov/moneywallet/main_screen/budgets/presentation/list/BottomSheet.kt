package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(
    budget: BudgetUiModel,
    onDismiss: () -> Unit,
    onEdit: (UUID) -> Unit,
    onDelete: (UUID, String) -> Unit
) {
    val modalBottomSheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = modalBottomSheetState,
        dragHandle = { }
    ) {
        Text(
            modifier = Modifier
                .padding(10.dp)
                .padding(start = 4.dp, top = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            text = budget.name
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
            thickness = 2.dp
        )

        val scope = rememberCoroutineScope()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    scope.launch {
                        modalBottomSheetState.hide()
                        onEdit(budget.id)
                    }
                }
                .padding(12.dp)
        ) {
            Icon(Icons.Default.Edit, contentDescription = null)
            Text(
                modifier = Modifier.padding(start = 8.dp),
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface,
                text = stringResource(id = R.string.budget_edit)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    scope.launch {
                        modalBottomSheetState.hide()
                        onDelete(budget.id, budget.name)
                    }
                }
                .padding(12.dp)
        ) {
            Icon(Icons.Default.Delete, contentDescription = null)
            Text(
                modifier = Modifier.padding(start = 8.dp),
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface,
                text = stringResource(id = R.string.budget_delete)
            )
        }
        Spacer(Modifier.size(12.dp))
    }
}

@PreviewLightDark
@Composable
private fun PreviewBottomSheets() {
    AppTheme {
        BottomSheet(
            budget = BudgetUiModel(
                id = UUID.randomUUID(),
                period = "Period",
                name = "name",
                percent = .17f,
                percentText = "17%",
                limit = BigDecimal.TEN,
                limitText = "$10.12",
                balance = BigDecimal(500.12),
                balanceText = "$500.12"
            ),
            onDismiss = { },
            onEdit = {},
            onDelete = { _, _ -> }
        )
    }
}
