package ru.alexeystarchikov.moneywallet.preferences.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.application.AppTracer
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import javax.inject.Inject

@HiltViewModel
class PreferencesViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val preferenceAccessor: PreferenceAccessor,
    private val tracer: AppTracer
) : ViewModel() {
    val screen
        get() = savedStateHandle.getStateFlow("preference_screen", PreferenceScreen.Application.toString())
            .map { PreferenceScreen.from(it) }
            .stateIn(viewModelScope, SharingStarted.Lazily, PreferenceScreen.Application)

    fun setActiveScreen(value: PreferenceScreen) {
        savedStateHandle["preference_screen"] = value.toString()
        tracer.event("PreferenceNavigation", mapOf("screen" to value.toString()))
    }

    val showNotificationPreferences
        get() = preferenceAccessor.extendedPreferencesFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.extendedPreferences
        )
}
