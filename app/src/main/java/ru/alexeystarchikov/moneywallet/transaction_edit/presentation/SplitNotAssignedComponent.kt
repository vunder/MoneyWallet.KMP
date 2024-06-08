package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import android.content.res.Configuration
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitSumAmount

@Composable
fun SplitNotAssignedComponent(value: State<SplitSumAmount>) {
    val v = value.value

    Row {
        when (v) {
            is SplitSumAmount.NotAssigned -> {
                Text(
                    text = stringResource(id = R.string.splits_not_assigned_amount),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.size(4.dp))
                Text(
                    text = v.extra,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            is SplitSumAmount.Exceed -> {
                Text(
                    text = stringResource(id = R.string.splits_above_amount),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.size(4.dp))
                Text(
                    text = v.amount,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            else -> {}
        }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreviewNotAssigned() {
    AppTheme {
        SplitNotAssignedComponent(remember {
            mutableStateOf(SplitSumAmount.NotAssigned("$100", "$34.2"))
        })
    }
}

@Preview
@Composable
private fun PreviewExceed() {
    AppTheme {
        SplitNotAssignedComponent(remember {
            mutableStateOf(SplitSumAmount.Exceed("$100", "$34.2"))
        })
    }
}