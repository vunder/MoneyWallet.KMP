package ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.time.LocalDate
import java.util.Date

@Composable
fun RecurringStartDateComponent(
    modifier: Modifier = Modifier,
    value: State<TransactionDate>
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(id = R.string.recurring_date),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = value.value.dateText,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewRecurringStartDateComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme(), useDynamicColor = true) {
        RecurringStartDateComponent(value = remember {
            mutableStateOf(
                TransactionDate(
                    null,
                    LocalDate.now(),
                    "24.06.2024",
                    "",
                    Date()
                )
            )
        })
    }
}