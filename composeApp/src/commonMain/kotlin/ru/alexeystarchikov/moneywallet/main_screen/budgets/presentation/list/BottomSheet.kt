package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_delete_24
import moneywallet.composeapp.generated.resources.baseline_edit_24
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.budget_edit
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetDivider
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetItem
import ru.alexeystarchikov.moneywallet.presentation.BottomSheetSystemSpacer
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(
    budget: BudgetUiModel,
    onDismiss: () -> Unit,
    onEdit: (Uuid) -> Unit,
    onDelete: (Uuid, String) -> Unit
) {
    val modalBottomSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)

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

        BottomSheetDivider()

        val scope = rememberCoroutineScope()
        BottomSheetItem(
            icon = Res.drawable.baseline_edit_24,
            text = stringResource(Res.string.budget_edit),
            onClick = {
                scope.launch {
                    modalBottomSheetState.hide()
                    onEdit(budget.id)
                }
            }
        )

        BottomSheetItem(
            icon = Res.drawable.baseline_delete_24,
            text = stringResource(Res.string.budget_delete),
            onClick = {
                scope.launch {
                    modalBottomSheetState.hide()
                    onDelete(budget.id, budget.name)
                }
            }
        )

        BottomSheetSystemSpacer()
    }
}

@Preview
@Composable
private fun PreviewBottomSheets() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BottomSheet(
            budget = BudgetUiModel(
                id = Uuid.new(),
                period = "Period",
                name = "name",
                percent = .17f,
                percentText = "17%",
                limit = BigDecimal.TEN,
                limitText = "$10.12",
                balance = BigDecimal.fromDouble(500.12),
                balanceText = "$500.12"
            ),
            onDismiss = { },
            onEdit = {},
            onDelete = { _, _ -> }
        )
    }
}
