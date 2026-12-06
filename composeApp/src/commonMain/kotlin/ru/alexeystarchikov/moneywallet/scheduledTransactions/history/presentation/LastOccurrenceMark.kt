package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_warning_24
import moneywallet.composeapp.generated.resources.schedule_last_occurrence_warning
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel

@Composable
fun LastOccurrenceMark(item: HistoryItemModel) {
    if (!item.isLastOccurrence) return
    Icon(
        painter = painterResource(Res.drawable.baseline_warning_24),
        contentDescription = stringResource(Res.string.schedule_last_occurrence_warning),
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(start = 4.dp).size(18.dp)
    )
}
