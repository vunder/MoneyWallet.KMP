package ru.alexeystarchikov.moneywallet.map.presentation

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
import dev.icerock.moko.permissions.PermissionState
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.map.application.MapViewModel
import ru.alexeystarchikov.moneywallet.map.domain.MapMode
import ru.alexeystarchikov.moneywallet.presentation.dialogs.LocationPermissionRationaleDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.transaction_edit.application.LocationPermissionsViewModel
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.persistentListOf
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsOnMapScreen(
    modifier: Modifier = Modifier,
    viewModel: MapViewModel,
    onMarkerClick: (Uuid) -> Unit,
    onGoBack: () -> Unit
) {
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = LocalSnackbarHostState.current) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(stringResource(Res.string.transactions_on_map)) },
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
                                    painterResource(Res.drawable.ic_map_markers_black_24dp),
                                    stringResource(Res.string.transactions_on_map_markers)
                                )
                            },
                            text = { Text(stringResource(Res.string.transactions_on_map_markers)) },
                            onClick = {
                                menu = false
                                viewModel.viewMarkers()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    painterResource(Res.drawable.ic_map_heatmap_24),
                                    stringResource(Res.string.transactions_on_map_heatmap)
                                )
                            },
                            text = { Text(stringResource(Res.string.transactions_on_map_heatmap)) },
                            onClick = {
                                menu = false
                                viewModel.viewHeatmap()
                            }
                        )
                    }
                    IconButton(onClick = { menu = true }) {
                        if (mode == MapMode.Markers) {
                            Icon(
                                painterResource(Res.drawable.ic_map_markers_black_24dp),
                                stringResource(Res.string.transactions_on_map_markers)
                            )
                        } else {
                            Icon(
                                painterResource(Res.drawable.ic_map_heatmap_24),
                                stringResource(Res.string.transactions_on_map_heatmap)
                            )
                        }
                    }
                }
            )
        }
    ) { contentPadding ->
        var showLocationRationalDialog by rememberSaveable { mutableStateOf(false) }
        var askedForLocation by rememberSaveable { mutableStateOf(false) }
        var locationEnabled by rememberSaveable { mutableStateOf(false) }
        val permissionsFactory = rememberPermissionsControllerFactory()
        val permissionsController = remember(permissionsFactory) {
            permissionsFactory.createPermissionsController()
        }

        BindEffect(permissionsController)

        val locationPermissionsViewModel = androidx.lifecycle.viewmodel.compose.viewModel {
            LocationPermissionsViewModel(permissionsController)
        }

        LaunchedEffect(
            locationPermissionsViewModel.locationState,
            locationPermissionsViewModel.coarseState
        ) {
            locationEnabled = locationPermissionsViewModel.locationState == PermissionState.Granted
                    || locationPermissionsViewModel.coarseState == PermissionState.Granted
            viewModel.setCanTrackLocation(locationEnabled)
        }

        LaunchedEffect(Unit) {
            if (locationPermissionsViewModel.allNotGranted() && !askedForLocation) {
                askedForLocation = false
                showLocationRationalDialog = true
            } else if (locationPermissionsViewModel.anyGranted())
                viewModel.setCanTrackLocation(true)
        }
        if (showLocationRationalDialog) {
            LocationPermissionRationaleDialog(
                onDismiss = { showLocationRationalDialog = false },
                onRequest = {
                    showLocationRationalDialog = false
                    locationPermissionsViewModel.provideOrRequestLocationPermission()
                    locationPermissionsViewModel.provideOrRequestCoarsePermission()
                },
                onDeny = { showLocationRationalDialog = false }
            )
        }

        val scrolledToLocation = rememberSaveable { mutableStateOf(false) }
        val cameraPosition = rememberSaveable { mutableStateOf<Pair<Double, Double>?>(null) }

        if (!scrolledToLocation.value) {
            LaunchedEffect(Unit) {
                Log.d("", "LaunchedEffect to get location")
                viewModel.location.collect {
                    Log.d("", "got location $it")
                    cameraPosition.value = it
                    viewModel.gotLocation()
                    scrolledToLocation.value = true
                }
            }
        }

        val mode by viewModel.mode.collectAsState()
        val points by viewModel.data.collectAsState(initial = persistentListOf())

        TransactionsOnMapContent(
            modifier = Modifier.padding(contentPadding).fillMaxSize(),
            myLocationEnabled = locationEnabled,
            cameraPosition = cameraPosition,
            mode = mode,
            points = points,
            onGeoBounds = viewModel::setBounds,
            onMarkerClick = onMarkerClick
        )
    }
}