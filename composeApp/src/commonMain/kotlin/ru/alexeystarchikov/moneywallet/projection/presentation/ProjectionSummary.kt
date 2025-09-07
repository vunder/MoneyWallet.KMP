package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.projection_scheduled_balance
import moneywallet.composeapp.generated.resources.projection_total
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ProjectionSummary(
    modifier: Modifier = Modifier,
    projectedTotal: String,
    projectedBalance: String
) {
    Column(modifier = modifier) {
        Row {
            Text(
                text = stringResource(Res.string.projection_total),
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.size(8.dp))
            Text(text = projectedTotal)
        }
        Row {
            Text(
                text = stringResource(Res.string.projection_scheduled_balance),
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.size(8.dp))
            Text(text = projectedBalance)
        }
    }
}

@Preview
@Composable
fun PreviewProjectionSummary() {
    AppTheme {
        ProjectionSummary(
            modifier = Modifier.width(500.dp),
            projectedTotal = "670 228,65Kc",
            projectedBalance = "1 691 584,48Kc"
        )
    }
}