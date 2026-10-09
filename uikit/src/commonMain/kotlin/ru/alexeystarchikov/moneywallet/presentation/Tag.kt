package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun Tag(tag: String, modifier: Modifier = Modifier) {
    Badge(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = tag,
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSecondaryContainer),
            fontSize = 10.sp,
            lineHeight = 10.sp
        )
    }
}

@Preview
@Composable
private fun PreviewTag() {
    AppTheme {
        Tag("Foo")
    }
}

@Preview
@Composable
private fun PreviewTagFlow() {
    AppTheme {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Foo", "Sample tag", "Boo").forEach {
                Tag(tag = it)
            }
        }
    }
}
