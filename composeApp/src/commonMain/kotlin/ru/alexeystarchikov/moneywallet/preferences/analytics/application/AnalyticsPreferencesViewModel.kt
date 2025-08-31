package ru.alexeystarchikov.moneywallet.preferences.analytics.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PermissionsController

class AnalyticsPreferencesViewModel(
    private val preferenceAccessor: AnalyticsPreferenceAccessor,
    private val permissionsController: PermissionsController
) : ViewModel() {
    val crashReports = preferenceAccessor.crashReportsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setCrashReports(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setCrashReports(value)
    }

    val sendAnalytics = preferenceAccessor.sendAnalyticsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setSendAnalytics(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setSendAnalytics(value)
    }

    fun hasAnalyticsPermissions() = permissionsController.hasAnalyticsPermission()

    fun requestPermissions() = permissionsController.requestAnalyticsPermission()
}
