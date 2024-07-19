package ru.alexeystarchikov.moneywallet.map.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.FragmentMapviewBinding
import ru.alexeystarchikov.moneywallet.map.application.MapViewModel
import ru.alexeystarchikov.moneywallet.map.domain.GeoBounds
import ru.alexeystarchikov.moneywallet.map.domain.MapMode
import ru.alexeystarchikov.moneywallet.presentation.dialogs.LocationPermissionRationaleDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun MapViewScreen(
    modifier: Modifier = Modifier,
    viewModel: MapViewModel,
    onMarkerClick: (UUID) -> Unit,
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
        var showLocationRationalDialog by rememberSaveable { mutableStateOf(false) }
        val locationPermission = rememberMultiplePermissionsState(
            permissions = listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            onPermissionsResult = {
                val available = it.values.contains(true)
                viewModel.setCanTrackLocation(available)
            }
        )

        LaunchedEffect(Unit) {
            if (locationPermission.permissions.all { !it.status.isGranted } && locationPermission.shouldShowRationale) {
                showLocationRationalDialog = true
            } else if (locationPermission.permissions.any { it.status.isGranted }) {
                viewModel.setCanTrackLocation(true)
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

        LaunchedEffect(Unit) {
            viewModel.location.collect {
                Log.d("", "got location $it")
//                cameraPositionState.move(
//                    CameraUpdateFactory.newCameraPosition(
//                        CameraPosition.fromLatLngZoom(
//                            LatLng(it.first, it.second), 17f
//                        )
//                    )
//                )
                viewModel.gotLocation()
            }
        }

        val points by viewModel.data.collectAsState(initial = emptyList())
        val mode by viewModel.mode.collectAsState()

        AndroidView(
            modifier = modifier
                .padding(contentPadding)
                .fillMaxSize(),
            factory = { context ->
                val binding = FragmentMapviewBinding.inflate(LayoutInflater.from(context), null, false)
                binding.hMap.onCreate(Bundle())// savedInstanceState?.getBundle("MapViewBundleKey"))
                binding.hMap.getMapAsync { map ->
                    map?.setOnMapLoadedCallback {
                        map.setOnCameraIdleListener {
                            val bounds = map.projection.visibleRegion.latLngBounds
                            viewModel.setBounds(
                                GeoBounds(
                                    bounds.southwest.latitude, bounds.southwest.longitude,
                                    bounds.northeast.latitude, bounds.northeast.longitude
                                )
                            )
                        }
                        map.setOnInfoWindowClickListener { marker ->
//                            _markers[marker.id]?.let {
//                                onMarkerClick(marker.id.toUUID())
//                            }
                        }

//                        observeMapData()
                    }
                    map?.uiSettings?.isZoomControlsEnabled = true
                    map?.uiSettings?.isMyLocationButtonEnabled = true
                    if (ActivityCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        || ActivityCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        map?.isMyLocationEnabled = true
                    }
                }
                binding.root
            },
            update = {}
        )

//        GoogleMap(
//            modifier = Modifier
//                .padding(contentPadding)
//                .fillMaxWidth(),
//            uiSettings = uiSettings,
//            properties = properties,
//            cameraPositionState = cameraPositionState
//        ) {
//            if (mode == MapMode.Markers) {
//                val markers = remember(points) {
//                    points
//                        .map {
//                            MapMarker(
//                                it.id,
//                                "${it.date}: ${it.amount}",
//                                LatLng(it.lat, it.lon)
//                            )
//                        }
//                }
//
//                Clustering(
//                    items = markers,
//                    onClusterItemInfoWindowClick = {
//                        onMarkerClick(it.id)
//                    }
//                )
//            } else {
//                val heatPoints = remember(points) { points.map { LatLng(it.lat, it.lon) } }
//
//                TileOverlay(
//                    tileProvider = HeatmapTileProvider.Builder()
//                        .radius(20)
//                        .maxIntensity(1.0)
//                        .data(heatPoints)
//                        .build()
//                )
//            }
//        }
    }
}