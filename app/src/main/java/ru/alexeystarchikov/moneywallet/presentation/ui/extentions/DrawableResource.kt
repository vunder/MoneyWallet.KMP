package ru.alexeystarchikov.moneywallet.presentation.ui.extentions

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource

/**
 * Wrapper for drawable resources to avoid recomposition
 * Because painterResource is unstable, while integer resource identification is stable
 */
@Composable
fun DrawableResource(drawableResId: Int, modifier: Modifier = Modifier, contentDescription: String = "") {
    val painter = painterResource(id = drawableResId)
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier
    )
}
