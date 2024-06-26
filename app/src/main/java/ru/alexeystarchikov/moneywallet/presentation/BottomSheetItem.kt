package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun BottomSheetItem(
    icon: ImageVector,
    text: String,
    description: String = "",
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
            Icon(icon, null)
            Spacer(Modifier.size(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                )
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

@PreviewLightDark
@Composable
private fun PreviewBottomSheetItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BottomSheetItem(
            icon = Icons.Default.AcUnit,
            text = "Bottom sheet item",
            onClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewBottomSheetItemWithDescription() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BottomSheetItem(
            icon = Icons.Default.AcUnit,
            text = "Bottom sheet item",
            description = "Some description here",
            onClick = {}
        )
    }
}