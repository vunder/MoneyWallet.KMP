package ru.alexeystarchikov.moneywallet.map_google.presentation

import android.content.Context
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.take
import ru.alexeystarchikov.moneywallet.domain.Location
import ru.alexeystarchikov.moneywallet.map.LocationSelectUseCase
import ru.alexeystarchikov.moneywallet.map_google.MapsHelper

class GoogleLocationSelectUseCase(context: Context) : LocationSelectUseCase {
    @Composable
    override fun invoke(
        modifier: Modifier,
        lat: Double?,
        lon: Double?,
        isTempPosition: Boolean,
        locationsFlow: Flow<Location?>,
        onConfirm: (Double, Double) -> Unit,
        onDismiss: () -> Unit
    ) {
        val uiSettings by remember {
            mutableStateOf(
                MapUiSettings(
                    zoomControlsEnabled = true,
                    myLocationButtonEnabled = true
                )
            )
        }
        val properties by remember {
            mutableStateOf(
                MapProperties(isMyLocationEnabled = true, isIndoorEnabled = true)
            )
        }

        val cameraPositionState = rememberCameraPositionState {
            if (lat != null && lon != null) {
                move(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.fromLatLngZoom(LatLng(lat, lon), 17f)
                    )
                )
            }
        }

        LaunchedEffect(Unit) {
            locationsFlow.filterNotNull().take(1).collect {
                cameraPositionState.move(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.fromLatLngZoom(
                            LatLng(it.latitude, it.longitude), 17f
                        )
                    )
                )
            }
        }

        var markerPosition by remember {
            mutableStateOf(
                if (lat != null && lon != null)
                    LatLng(lat, lon)
                else
                    null
            )
        }
        val markerState = rememberUpdatedMarkerState(position = LatLng(lat ?: 0.0, lon ?: 0.0))
        var tempPosition by remember { mutableStateOf(isTempPosition) }

        Surface(modifier = modifier) {
            Column {
                GoogleMap(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    uiSettings = uiSettings,
                    properties = properties,
                    cameraPositionState = cameraPositionState,
                    onMapClick = {
                        markerPosition = it
                        markerState.position = it
                        tempPosition = false
                    }
                ) {
                    Marker(
                        state = markerState,
                        alpha = if (tempPosition) .6f else 1f,
                        visible = markerPosition != null
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(id = ru.alexeystarchikov.moneywallet.map.R.string.dialog_cancel))
                    }
                    TextButton(onClick = {
                        if (tempPosition || markerPosition == null)
                            onDismiss()
                        else
                            onConfirm(markerPosition!!.latitude, markerPosition!!.longitude)
                    }) {
                        Text(stringResource(id = ru.alexeystarchikov.moneywallet.map.R.string.dialog_ok))
                    }
                }
            }
        }
    }

    init {
        MapsHelper.initialize(context)
    }
}
