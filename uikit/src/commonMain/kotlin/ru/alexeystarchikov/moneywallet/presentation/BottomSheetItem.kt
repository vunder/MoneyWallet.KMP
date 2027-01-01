package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.uikit.generated.resources.Res
import moneywallet.uikit.generated.resources.baseline_clear_all_24
import moneywallet.uikit.generated.resources.baseline_refresh_24
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun BottomSheetItem(
    icon: DrawableResource,
    text: String,
    description: String = "",
    color: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(icon), null, tint = color)
            Spacer(Modifier.size(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(color = color)
            )
        }
        if (description.isNotBlank())
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                fontSize = 14.sp
            )
    }
}

@Preview
@Composable
private fun PreviewBottomSheetItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BottomSheetItem(
            icon = Res.drawable.baseline_refresh_24,
            text = "Bottom sheet item",
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewBottomSheetItemWithDescription() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BottomSheetItem(
            icon = Res.drawable.baseline_clear_all_24,
            text = "Bottom sheet item",
            description = "Some description here",
            onClick = {}
        )
    }
}
