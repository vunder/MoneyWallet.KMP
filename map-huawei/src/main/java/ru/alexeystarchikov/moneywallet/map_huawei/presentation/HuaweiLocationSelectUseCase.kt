package ru.alexeystarchikov.moneywallet.map_huawei.presentation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import com.huawei.hms.maps.CameraUpdateFactory
import com.huawei.hms.maps.HuaweiMap
import com.huawei.hms.maps.MapsInitializer
import com.huawei.hms.maps.model.LatLng
import com.huawei.hms.maps.model.Marker
import com.huawei.hms.maps.model.MarkerOptions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.take
import ru.alexeystarchikov.moneywallet.domain.Location
import ru.alexeystarchikov.moneywallet.map.LocationSelectUseCase

class HuaweiLocationSelectUseCase(context: Context) : LocationSelectUseCase {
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
        val hMap = remember { mutableStateOf<HuaweiMap?>(null) }
        val hMarker = remember { mutableStateOf<Marker?>(null) }

        LaunchedEffect(Unit) {
            locationsFlow.filterNotNull().take(1).collect {
                hMap.value?.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng(
                            it.latitude,
                            it.longitude
                        ), 18f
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
        var tempPosition by remember { mutableStateOf(isTempPosition) }

        Surface(modifier = modifier) {
            Column {
                AndroidView(
                    modifier = modifier.weight(1f),
                    factory = { context ->
                        com.huawei.hms.maps.MapView(context).apply {
                            onCreate(null) // savedInstanceState?.getBundle("MapViewBundleKey"))
                            getMapAsync { map ->
                                hMap.value = map
                                map?.setOnMapLoadedCallback {
                                    map.setOnMapClickListener {
                                        markerPosition = it
                                        hMarker.value?.position = it
                                        hMarker.value?.isVisible = true
                                        hMarker.value?.alpha = 1f
                                        tempPosition = false
                                    }
                                }
                                if (ActivityCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    || ActivityCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                ) {
                                    map?.uiSettings?.isZoomControlsEnabled = true
                                    map?.uiSettings?.isMyLocationButtonEnabled = true
                                    map?.isMyLocationEnabled = true
                                }

                                if (lat != null && lon != null) {
                                    map.moveCamera(
                                        CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), 18f)
                                    )
                                }
                                hMarker.value = map.addMarker(
                                    MarkerOptions()
                                        .position(LatLng(lat ?: 0.0, lon ?: 0.0))
                                        .visible(lat != null)
                                        .alpha(if (tempPosition) .6f else 1f)
                                )
                            }
                        }

                    },
                    update = {}
                )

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
        MapsInitializer.initialize(context)
    }
}
