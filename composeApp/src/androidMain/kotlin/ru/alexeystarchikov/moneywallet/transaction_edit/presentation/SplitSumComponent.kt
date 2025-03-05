package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitSumAmount

@Composable
fun SplitSumComponent(value: State<SplitSumAmount>) {
    if (value.value !is SplitSumAmount.Normal)
        Row {
            Text(
                stringResource(id = R.string.splits_sum_amount),
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.size(4.dp))
            Text(
                text = value.value.amount,
                style = MaterialTheme.typography.bodyLarge
            )
        }
}