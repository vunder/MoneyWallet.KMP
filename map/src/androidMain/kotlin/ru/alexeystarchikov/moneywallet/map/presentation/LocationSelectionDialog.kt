package ru.alexeystarchikov.moneywallet.map.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.Flow
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.map.LocationSelectUseCase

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
    val useCase = koinInject<LocationSelectUseCase>()
    useCase.invoke(
        modifier,
        lat,
        lon,
        isTempPosition,
        locationsFlow,
        onConfirm,
        onDismiss
    )
}
