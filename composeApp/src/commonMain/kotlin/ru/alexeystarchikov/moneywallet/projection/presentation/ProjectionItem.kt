package ru.alexeystarchikov.moneywallet.projection.presentation

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ProjectionItem(
    modifier: Modifier = Modifier
) {

}

@Preview
@Composable
private fun PreviewProjectionItem() {
    AppTheme {
        ProjectionItem(
            modifier = Modifier.width(500.dp)
        )
    }
}