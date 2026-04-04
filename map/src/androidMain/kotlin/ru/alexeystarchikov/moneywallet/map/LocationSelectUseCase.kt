package ru.alexeystarchikov.moneywallet.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.domain.Location

interface LocationSelectUseCase {
    @Composable
    operator fun invoke(
        modifier: Modifier,
        lat: Double?,
        lon: Double?,
        isTempPosition: Boolean,
        locationsFlow: Flow<Location?>,
        onConfirm: (Double, Double) -> Unit,
        onDismiss: () -> Unit
    )
}
