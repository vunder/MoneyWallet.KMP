package ru.alexeystarchikov.moneywallet.Reports.widget

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R

@Composable
fun ReportsListWidgetItem(
    modifier: Modifier = Modifier,
    name: String,
    description: String,
    mode: Int,
    selected: Boolean,
    onClick: () -> Unit,
    onChangeMode: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(visible = selected) {
            Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.size(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                maxLines = 1,
                fontSize = 24.sp,
                text = name,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                fontSize = 16.sp,
                text = description,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (selected) {
            IconButton(onClick = onChangeMode, modifier = Modifier.padding(end = 8.dp)) {
                Icon(
                    when (mode) {
                        0 -> Icons.AutoMirrored.Filled.ShowChart
                        1 -> Icons.Default.BarChart
                        2 -> Icons.Default.PieChart
                        else -> Icons.AutoMirrored.Filled.ShowChart
                    },
                    null
                )
            }
        }
    }
}
