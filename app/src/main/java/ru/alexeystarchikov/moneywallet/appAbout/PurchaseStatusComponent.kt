package ru.alexeystarchikov.moneywallet.appAbout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun PurchaseStatusComponent(
    modifier: Modifier = Modifier,
    status: PurchaseStatus,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = modifier
    ) {
        Text(stringResource(R.string.prefs_about_purchase_caption))
        val textColor = if (status == PurchaseStatus.Purchased)
            MaterialTheme.colorScheme.onSurface
        else
            MaterialTheme.colorScheme.primary
        Text(
            modifier = Modifier
                .padding(start = 8.dp)
                .clickable(
                    enabled = onClick != null && status != PurchaseStatus.Purchased,
                    onClick = { onClick?.invoke() }
                ),
            color = textColor,
            text = when (status) {
                PurchaseStatus.Unknown -> "N/A"
                PurchaseStatus.Purchased -> stringResource(R.string.prefs_about_purchase_status_true)
                PurchaseStatus.NotPurchased -> stringResource(R.string.prefs_about_purchase_status_false)
            }
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewUnknown() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        PurchaseStatusComponent(status = PurchaseStatus.Unknown) {}
    }
}

@PreviewLightDark
@Composable
private fun PreviewPurchased() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        PurchaseStatusComponent(status = PurchaseStatus.Purchased) {}
    }
}

@PreviewLightDark
@Composable
private fun PreviewNotPurchased() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        PurchaseStatusComponent(status = PurchaseStatus.NotPurchased) {}
    }
}
