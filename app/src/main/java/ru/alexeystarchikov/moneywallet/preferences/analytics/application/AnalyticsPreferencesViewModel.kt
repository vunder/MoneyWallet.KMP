package ru.alexeystarchikov.moneywallet.preferences.analytics.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import javax.inject.Inject

@HiltViewModel
class AnalyticsPreferencesViewModel @Inject constructor(
    private val preferenceAccessor: PreferenceAccessor
) : ViewModel() {
    val crashReports
        get() = preferenceAccessor.crashReportsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.crashReports
            )

    fun setCrashReports(value: Boolean) {
        preferenceAccessor.crashReports = value
    }

    val autoSendCrashReports
        get() = preferenceAccessor.autoSendCrashReportsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.autoSendCrashReports
            )

    fun setAutoSendCrashReports(value: Boolean) {
        preferenceAccessor.autoSendCrashReports = value
    }

    val sendAnalytics
        get() = preferenceAccessor.sendAnalyticsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.sendAnalytics
            )

    fun setSendAnalytics(value: Boolean) {
        preferenceAccessor.sendAnalytics = value
    }
}
