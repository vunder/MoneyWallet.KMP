package ru.alexeystarchikov.moneywallet.preferences.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Theme
import javax.inject.Inject

enum class DaysEnum {
    `1day`, `3days`, `7days`
}

@HiltViewModel
class DatabasePreferencesViewModel @Inject constructor(
    private val preferenceAccessor: PreferenceAccessor
) : ViewModel() {
    val autoBackup
        get() = preferenceAccessor.autoBackupFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.autoBackup
        )

    fun setAutoBackup(value: Boolean) {
        preferenceAccessor.autoBackup = value
    }

    val autoBackupPeriod
        get() = preferenceAccessor.autoBackupPeriodFlow
            .map { DaysEnum.valueOf(it) }
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                DaysEnum.valueOf(preferenceAccessor.autoBackupPeriod)
            )

    fun setAutoBackupPeriod(value: DaysEnum) {
        preferenceAccessor.autoBackupPeriod = value.name
    }
}
