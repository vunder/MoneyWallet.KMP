package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import moneywallet.uikit.generated.resources.Res
import moneywallet.uikit.generated.resources.baseline_arrow_back_24
import org.jetbrains.compose.resources.painterResource

@Composable
fun BackNavigationButton(contentDescription: String? = null, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painterResource(Res.drawable.baseline_arrow_back_24),
            contentDescription = contentDescription
        )
    }
}
