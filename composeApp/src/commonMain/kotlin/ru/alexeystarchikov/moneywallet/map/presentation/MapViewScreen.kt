package ru.alexeystarchikov.moneywallet.map.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.map.application.MapViewModel
import kotlin.uuid.Uuid

@Composable
expect fun MapViewScreen(
    modifier: Modifier = Modifier,
    viewModel: MapViewModel,
    onMarkerClick: (Uuid) -> Unit,
    onGoBack: () -> Unit
)