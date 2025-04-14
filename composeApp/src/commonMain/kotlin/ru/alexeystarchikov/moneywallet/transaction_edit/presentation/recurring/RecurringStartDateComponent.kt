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
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.recurring_date
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun RecurringStartDateComponent(
    modifier: Modifier = Modifier,
    value: State<TransactionDate>
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(Res.string.recurring_date),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = value.value.dateText,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

//@PreviewLightDark
@Preview
@Composable
private fun PreviewRecurringStartDateComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme(), useDynamicColor = true) {
        RecurringStartDateComponent(value = remember {
            mutableStateOf(
                TransactionDate(
                    null,
                    "24.06.2024",
                    "",
                    currentLocalDateTime()
                )
            )
        })
    }
}