package ru.alexeystarchikov.moneywallet.preferences.analytics.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor

class AnalyticsPreferencesViewModel(
    private val preferenceAccessor: AnalyticsPreferenceAccessor
) : ViewModel() {
    val crashReports = preferenceAccessor.crashReportsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setCrashReports(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.setCrashReports(value)
    }

    val autoSendCrashReports = preferenceAccessor.autoSendCrashReportsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setAutoSendCrashReports(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.setAutoSendCrashReports(value)
    }

    val sendAnalytics = preferenceAccessor.sendAnalyticsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setSendAnalytics(value: Boolean) = viewModelScope.launch {
        preferenceAccessor.setSendAnalytics(value)
    }
}
