package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import moneywallet.projection.generated.resources.Res
import moneywallet.projection.generated.resources.baseline_settings_24
import moneywallet.projection.generated.resources.projection_months
import moneywallet.projection.generated.resources.projection_years
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.projection.domain.Period

@Composable
fun ProjectionSliderMenu(
    period: Flow<Period>,
    onFactorChange: (Float) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false }
    ) {
        val rangePeriod by period.collectAsState(Period.Months(0))
        val factor = remember(rangePeriod.count) {
            when (rangePeriod) {
                is Period.Months -> rangePeriod.count - 1f
                is Period.Years -> rangePeriod.count + 10f
            }
        }
        val title = stringResource(
            when (rangePeriod) {
                is Period.Months -> Res.string.projection_months
                is Period.Years -> Res.string.projection_years
            },
            rangePeriod.count
        )
        ProjectionSlider(
            modifier = Modifier.padding(horizontal = 16.dp),
            value = factor,
            title = title,
            onFactorChange = { onFactorChange(it) }
        )
    }
    IconButton(
        onClick = { expanded = true }
    ) {
        Icon(painterResource(Res.drawable.baseline_settings_24), null)
    }
}
