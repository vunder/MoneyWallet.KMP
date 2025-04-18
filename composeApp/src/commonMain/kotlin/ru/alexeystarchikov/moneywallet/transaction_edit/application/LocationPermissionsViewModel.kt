package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.icerock.moko.permissions.DeniedAlwaysException
import dev.icerock.moko.permissions.DeniedException
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionState
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.RequestCanceledException
import dev.icerock.moko.permissions.location.COARSE_LOCATION
import dev.icerock.moko.permissions.location.LOCATION
import kotlinx.coroutines.launch

class LocationPermissionsViewModel(
    private val controller: PermissionsController
) : ViewModel() {
    var locationState by mutableStateOf(PermissionState.NotDetermined)
        private set
    var coarseState by mutableStateOf(PermissionState.NotDetermined)
        private set

    fun allNotGranted(): Boolean =
        locationState != PermissionState.Granted && coarseState != PermissionState.Granted

    fun anyGranted(): Boolean =
        locationState == PermissionState.Granted || coarseState == PermissionState.Granted

    fun provideOrRequestLocationPermission() = viewModelScope.launch {
        try {
            controller.providePermission(Permission.LOCATION)
            locationState = PermissionState.Granted
        } catch (e: DeniedAlwaysException) {
            locationState = PermissionState.DeniedAlways
        } catch (e: DeniedException) {
            locationState = PermissionState.Denied
        } catch (e: RequestCanceledException) {
            e.printStackTrace()
        }

        try {
            controller.providePermission(Permission.COARSE_LOCATION)
            coarseState = PermissionState.Granted
        } catch (e: DeniedAlwaysException) {
            coarseState = PermissionState.DeniedAlways
        } catch (e: DeniedException) {
            coarseState = PermissionState.Denied
        } catch (e: RequestCanceledException) {
            e.printStackTrace()
        }
    }

    fun provideOrRequestCoarsePermission() = viewModelScope.launch {
        try {
            controller.providePermission(Permission.COARSE_LOCATION)
            coarseState = PermissionState.Granted
        } catch (e: DeniedAlwaysException) {
            coarseState = PermissionState.DeniedAlways
        } catch (e: DeniedException) {
            coarseState = PermissionState.Denied
        } catch (e: RequestCanceledException) {
            e.printStackTrace()
        }
    }

    init {
        viewModelScope.launch {
            locationState = controller.getPermissionState(Permission.LOCATION)
            coarseState = controller.getPermissionState(Permission.COARSE_LOCATION)
        }
    }
}