package ru.alexeystarchikov.moneywallet.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.Location
import ru.alexeystarchikov.moneywallet.map.domain.GeoBounds
import ru.alexeystarchikov.moneywallet.map.domain.MapMode
import ru.alexeystarchikov.moneywallet.map.domain.TransactionInfo
import kotlin.uuid.Uuid

interface TransactionsOnMapUseCase {
    @Composable
    operator fun invoke(
        modifier: Modifier,
        myLocationEnabled: Boolean,
        cameraPosition: State<Pair<Double, Double>?>,
        mode: MapMode,
        points: ImmutableList<TransactionInfo>,
        onGeoBounds: (GeoBounds) -> Unit,
        onMarkerClick: (Uuid) -> Unit
    )
}
