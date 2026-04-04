package ru.alexeystarchikov.moneywallet.map.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.map.TransactionsOnMapUseCase
import ru.alexeystarchikov.moneywallet.map.domain.GeoBounds
import ru.alexeystarchikov.moneywallet.map.domain.MapMode
import ru.alexeystarchikov.moneywallet.map.domain.TransactionInfo
import kotlin.uuid.Uuid

@Composable
actual fun TransactionsOnMapContent(
    modifier: Modifier,
    myLocationEnabled: Boolean,
    cameraPosition: State<Pair<Double, Double>?>,
    mode: MapMode,
    points: ImmutableList<TransactionInfo>,
    onGeoBounds: (GeoBounds) -> Unit,
    onMarkerClick: (Uuid) -> Unit
) {
    val useCase = koinInject<TransactionsOnMapUseCase>()
    useCase.invoke(
        modifier,
        myLocationEnabled,
        cameraPosition,
        mode,
        points,
        onGeoBounds,
        onMarkerClick
    )
}
