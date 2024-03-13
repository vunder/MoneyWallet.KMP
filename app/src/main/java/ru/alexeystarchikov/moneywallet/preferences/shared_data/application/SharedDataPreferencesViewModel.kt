package ru.alexeystarchikov.moneywallet.preferences.shared_data.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.cloud.CloudService
import javax.inject.Inject

@HiltViewModel
class SharedDataPreferencesViewModel @Inject constructor(
    private val wrapper: CloudService,
    private val preferenceAccessor: PreferenceAccessor
) : ViewModel() {
}
