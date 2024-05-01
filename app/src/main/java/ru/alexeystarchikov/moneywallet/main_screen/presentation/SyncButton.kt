package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
fun SyncButton(
    enabled: Boolean,
    isRunning: Boolean,
    onClick: () -> Unit
) {
    IconButton(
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
