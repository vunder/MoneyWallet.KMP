package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalAnimationGraphicsApi::class)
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
        val image =
            AnimatedImageVector.animatedVectorResource(R.drawable.ic_sync_animated)
        Icon(
            painter = rememberAnimatedVectorPainter(
                image,
                isRunning
            ),
            contentDescription = stringResource(id = R.string.prefs_sync_button)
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

