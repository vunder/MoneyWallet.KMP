package ru.alexeystarchikov.moneywallet.map.presentation

import android.Manifest
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MapsComposeExperimentalApi
import com.google.maps.android.compose.clustering.Clustering
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.map.GeoBounds
import ru.alexeystarchikov.moneywallet.map.GeoPos
import ru.alexeystarchikov.moneywallet.map.MapMode
import ru.alexeystarchikov.moneywallet.map.MapViewFragment.MapMarker
import ru.alexeystarchikov.moneywallet.map.application.MapViewModel
import ru.alexeystarchikov.moneywallet.presentation.dialogs.LocationPermissionRationaleDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class,
    MapsComposeExperimentalApi::class
)
@Composable
fun MapViewScreen(
    modifier: Modifier = Modifier,
    viewModel: MapViewModel,
    onGoBack: () -> Unit
) {
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = LocalSnackbarHostState.current) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(stringResource(id = R.string.transactions_on_map)) },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    val mode by viewModel.mode.collectAsState()
                    var menu by remember { mutableStateOf(false) }

                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    painterResource(id = R.drawable.ic_map_markers_black_24dp),
                                    stringResource(id = R.string.transactions_on_map_markers)
                                )
                            },
                            text = { Text(stringResource(id = R.string.transactions_on_map_markers)) },
                            onClick = {
                                menu = false
                                viewModel.viewMarkers()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    painterResource(id = R.drawable.ic_map_heatmap_24),
                                    stringResource(id = R.string.transactions_on_map_heatmap)
                                )
                            },
                            text = { Text(stringResource(id = R.string.transactions_on_map_heatmap)) },
                            onClick = {
                                menu = false
                                viewModel.viewHeatmap()
                            }
                        )
                    }
                    IconButton(onClick = { menu = true }) {
                        if (mode == MapMode.Markers) {
                            Icon(
                                painterResource(id = R.drawable.ic_map_markers_black_24dp),
                                stringResource(id = R.string.transactions_on_map_markers)
                            )
                        } else {
                            Icon(
                                painterResource(id = R.drawable.ic_map_heatmap_24),
                                stringResource(id = R.string.transactions_on_map_heatmap)
                            )
                        }
                    }
                }
            )
        }
    ) { contentPadding ->
        val uiSettings by remember {
            mutableStateOf(
                MapUiSettings(
                    zoomControlsEnabled = true,
                    myLocationButtonEnabled = true
                )
            )
        }
        var properties by remember {
            mutableStateOf(
                MapProperties(isMyLocationEnabled = false, isIndoorEnabled = true)
            )
        }
        var showLocationRationalDialog by rememberSaveable { mutableStateOf(false) }
        val locationPermission = rememberMultiplePermissionsState(
            permissions = listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            onPermissionsResult = {
                val available = it.values.contains(true)
                viewModel.setCanTrackLocation(available)
                properties = properties.copy(isMyLocationEnabled = available)
            }
        )

        LaunchedEffect(Unit) {
            if (locationPermission.permissions.all { !it.status.isGranted } && locationPermission.shouldShowRationale) {
                showLocationRationalDialog = true
            } else if (locationPermission.permissions.any { it.status.isGranted }) {
                viewModel.setCanTrackLocation(true)
                properties = properties.copy(isMyLocationEnabled = true)
            }
        }
        if (showLocationRationalDialog) {
            LocationPermissionRationaleDialog(
                onDismiss = { showLocationRationalDialog = false },
                onRequest = {
                    showLocationRationalDialog = false
                    locationPermission.launchMultiplePermissionRequest()
                },
                onDeny = { showLocationRationalDialog = false }
            )
        }

        val cameraPositionState = rememberCameraPositionState()

        LaunchedEffect(Unit) {
            viewModel.location.collect {
                cameraPositionState.move(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.fromLatLngZoom(
                            LatLng(it.first, it.second), 17f
                        )
                    )
                )
                viewModel.gotLocation()
            }
        }

        LaunchedEffect(cameraPositionState) {
            snapshotFlow { cameraPositionState.position }
                .map { cameraPositionState.projection?.visibleRegion }
                .filterNotNull()
                .collect {
                    val bounds = it.latLngBounds
                    viewModel.setBounds(
                        GeoBounds(
                            bounds.southwest.latitude, bounds.southwest.longitude,
                            bounds.northeast.latitude, bounds.northeast.longitude
                        )
                    )
                }
        }

        val points by viewModel.data.collectAsState(initial = emptyList())

        GoogleMap(
            modifier = Modifier
                .padding(contentPadding)
                .fillMaxWidth(),
            uiSettings = uiSettings,
            properties = properties,
            cameraPositionState = cameraPositionState
        ) {
            val markers = points
                .map { GeoPos(it.location.latitude, it.location.longitude) to it }
                .map {
                    MapMarker(
                        it.second.transaction.id,
//                        "${mFormatter?.format(it.second.transaction.date)}: ${
                        "${it.second.transaction.date}: ${
                            it.second.currency.amountToText(
                                it.second.transaction.amount
                            )
                        }",
                        LatLng(it.first.lat, it.first.lon)
                    )
            }
            Clustering(
                items = markers,
                onClusterItemInfoWindowClick = {}
            )
        }
    }
}