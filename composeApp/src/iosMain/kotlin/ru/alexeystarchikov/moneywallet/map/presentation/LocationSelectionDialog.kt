package ru.alexeystarchikov.moneywallet.map.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import cinterop.LocationSelectMapView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.takeWhile
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.Log

@OptIn(ExperimentalForeignApi::class)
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
    var tempPosition by remember { mutableStateOf(isTempPosition) }
    val mapView = remember {
        LocationSelectMapView().apply {
            setCallbackWithCallback {
                Log.d("", "temp position callback")
                tempPosition = false
            }
            if (lat != null && lon != null) {
                setCameraPosWithLat(lat, lon)
                if (tempPosition)
                    setTempPosWithLat(lat, lon)
                else
                    setCurrentPositionWithLat(lat, lon)
            }
        }
    }

    LaunchedEffect(Unit) {
        locationsFlow.filterNotNull().take(1).collect {
            Log.d("", "collect - setCameraPosWithLat")
            mapView.setCameraPosWithLat(it.latitude, it.longitude)
        }
    }

    LaunchedEffect(Unit) {
        locationsFlow.filterNotNull().takeWhile { tempPosition }.collect {
            Log.d("", "collect - setTempPosWithLat")
            mapView.setTempPosWithLat(it.latitude, it.longitude)
        }
    }

    Surface(modifier = modifier) {
        Column {
            UIKitView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { mapView }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.dialog_cancel))
                }
                TextButton(onClick = {
                    if (!mapView.hasMarker())
                        onDismiss()
                    else
                        onConfirm(mapView.getLatitude(), mapView.getLongitude())
                }) {
                    Text(stringResource(Res.string.dialog_ok))
                }
            }
        }
    }
}