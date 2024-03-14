package ru.alexeystarchikov.moneywallet.preferences.shared_data.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.cloud.CloudService
import javax.inject.Inject

@HiltViewModel
class SharedDataPreferencesViewModel @Inject constructor(
    private val wrapper: CloudService,
    private val preferenceAccessor: PreferenceAccessor
) : ViewModel() {
    suspend fun init() = wrapper.init()

    suspend fun getSubscribers(): List<String> {
        init()
        return wrapper.getSubscribers()
    }
}
