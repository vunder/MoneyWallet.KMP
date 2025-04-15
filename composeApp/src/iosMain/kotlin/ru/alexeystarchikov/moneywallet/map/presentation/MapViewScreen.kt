package ru.alexeystarchikov.moneywallet.map.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.map.application.MapViewModel
import kotlin.uuid.Uuid

@Composable
actual fun MapViewScreen(
    modifier: Modifier,
    viewModel: MapViewModel,
    onMarkerClick: (Uuid) -> Unit,
    onGoBack: () -> Unit
) {
}