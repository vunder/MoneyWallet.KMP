package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Composable
fun ContextMenuItem(
    icon: ImageVector,
    text: String,
    onClick: ()->Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {onClick() }
            .padding(12.dp)
    ) {
        Icon(icon, contentDescription = null)
        Text(
            modifier = Modifier.padding(start = 8.dp),
            text = text,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
