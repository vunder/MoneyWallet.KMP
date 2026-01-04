package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_back_24
import moneywallet.composeapp.generated.resources.baseline_arrow_forward_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun BottomNavigation(
    hasBack: Boolean,
    canGoBack: Boolean,
    onBack: () -> Unit,
    hasForward: Boolean,
    canGoForward: Boolean,
    onForward: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (hasBack)
            FloatingActionButton(
                onClick = {
                    if (canGoBack)
                        onBack()
                },
                modifier = Modifier.alpha(if (canGoBack) 1f else .5f)
            ) {
                Icon(painterResource(Res.drawable.baseline_arrow_back_24), null)
            }
        else
            Spacer(modifier = Modifier)
        if (hasForward)
            FloatingActionButton(
                onClick = {
                    if (canGoForward)
                        onForward()
                },
                modifier = Modifier.alpha(if (canGoForward) 1f else .5f)
            ) {
                Icon(painterResource(Res.drawable.baseline_arrow_forward_24), null)
            }
        else
            Spacer(modifier = Modifier)
    }
}

@Preview
@Composable
private fun PreviewBottomNavigation() {
    AppTheme {
        BottomNavigation(
            hasBack = true,
            canGoBack = false,
            onBack = { },
            hasForward = true,
            canGoForward = true,
            onForward = {}
        )
    }
}

@Preview
@Composable
private fun PreviewForward() {
    AppTheme {
        BottomNavigation(
            hasBack = false,
            canGoBack = false,
            onBack = { },
            hasForward = true,
            canGoForward = true,
            onForward = {}
        )
    }
}

@Preview
@Composable
private fun PreviewBackward() {
    AppTheme {
        BottomNavigation(
            hasBack = true,
            canGoBack = false,
            onBack = { },
            hasForward = false,
            canGoForward = true,
            onForward = {}
        )
    }
}
