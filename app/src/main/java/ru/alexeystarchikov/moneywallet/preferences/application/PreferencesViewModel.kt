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
    val screenValue: PreferenceScreen?
        get() {
            val value = savedStateHandle.get<String>("preference_screen")
            return if (value.isNullOrBlank())
                null
            else
                PreferenceScreen.from(value)
        }

    val screen
        get() = savedStateHandle.getStateFlow("preference_screen", "")
            .map {
                if (it.isBlank())
                    null
                else
                    PreferenceScreen.from(it)
            }
            .stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun setActiveScreen(value: PreferenceScreen?) {
        if (value != null) {
            tracer.event("PreferenceNavigation", mapOf("screen" to value.toString()))
            savedStateHandle["preference_screen"] = value.toString()
        } else {
            tracer.event("PreferenceNavigation", mapOf("screen" to "default"))
            savedStateHandle["preference_screen"] = ""
        }
    }

    val extendedPreferences
        get() = preferenceAccessor.extendedPreferencesFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.extendedPreferences
        )

    val isProVersion
        get() = preferenceAccessor.isProVersionFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.extendedPreferences
        )
}
