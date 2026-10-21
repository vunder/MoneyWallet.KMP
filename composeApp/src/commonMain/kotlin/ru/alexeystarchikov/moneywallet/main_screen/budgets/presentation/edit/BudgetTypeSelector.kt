package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_drop_down_24
import moneywallet.composeapp.generated.resources.budget_type
import moneywallet.composeapp.generated.resources.budget_type_monthly
import moneywallet.composeapp.generated.resources.budget_type_one_time
import moneywallet.composeapp.generated.resources.budget_type_weekly
import moneywallet.composeapp.generated.resources.budget_type_yearly
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun BudgetTypeSelector(
    type: BudgetType,
    onChange: (BudgetType) -> Unit,
    enabled: Boolean = true
) {
    var dropDownMenu by remember { mutableStateOf(false) }
    val items = mapOf(
        BudgetType.Weekly to stringResource(Res.string.budget_type_weekly),
        BudgetType.Monthly to stringResource(Res.string.budget_type_monthly),
        BudgetType.Yearly to stringResource(Res.string.budget_type_yearly),
        BudgetType.OneTime to stringResource(Res.string.budget_type_one_time)
    )
    Column(modifier = Modifier.clickable(enabled = enabled) { dropDownMenu = true }) {
        Text(
            stringResource(Res.string.budget_type),
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = items[type] ?: "",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp
            )
            Icon(
                painterResource(Res.drawable.baseline_arrow_drop_down_24),
                null,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        DropdownMenu(expanded = dropDownMenu, onDismissRequest = { dropDownMenu = false }) {
            BudgetType.entries.forEach {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = items[it] ?: "",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        dropDownMenu = false
                        onChange(it)
                    }
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewBudgetTypeSelector() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BudgetTypeSelector(
            type = BudgetType.Monthly,
            onChange = {}
        )
    }
}
