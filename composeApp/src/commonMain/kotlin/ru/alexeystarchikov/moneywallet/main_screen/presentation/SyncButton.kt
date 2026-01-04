package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.tooling.preview.Preview
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_sync_24
import moneywallet.composeapp.generated.resources.prefs_sync_button
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SyncButton(
    modifier: Modifier = Modifier,
    enabled: Boolean,
    isRunning: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        modifier = modifier,
        enabled = enabled,
        onClick = onClick
    ) {
        val infiniteTransition = rememberInfiniteTransition()
        val rotation by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (if (isRunning) 360f else 0f),
            animationSpec = infiniteRepeatable(
                animation = tween(2000),
                repeatMode = RepeatMode.Restart
            )
        )
        Icon(
            painterResource(Res.drawable.baseline_sync_24),
            contentDescription = stringResource(Res.string.prefs_sync_button),
            modifier = Modifier.rotate(rotation)
        )
    }
}

@Preview
@Composable
private fun PreviewSyncButton() {
    AppTheme {
        SyncButton(enabled = true, isRunning = false, onClick = {})
    }
}
