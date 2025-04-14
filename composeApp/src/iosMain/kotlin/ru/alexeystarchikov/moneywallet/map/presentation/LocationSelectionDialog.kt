package ru.alexeystarchikov.moneywallet.map.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.Flow

@Composable
actual fun LocationSelectionDialog(
    modifier: Modifier,
    lat: Double?,
    lon: Double?,
    isTempPosition: Boolean,
    locationsFlow: Flow<ru.alexeystarchikov.moneywallet.domain.Location?>,
    onConfirm: (Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
}