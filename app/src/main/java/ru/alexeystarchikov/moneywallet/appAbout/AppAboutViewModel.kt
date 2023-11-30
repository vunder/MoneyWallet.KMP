package ru.alexeystarchikov.moneywallet.appAbout

import android.content.Context
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import javax.inject.Inject

@HiltViewModel
class AppAboutViewModel @Inject constructor(
    private val preferenceAccessor: PreferenceAccessor
) : ViewModel() {
    private val _purchaseStateFlow = MutableStateFlow(preferenceAccessor.proVersionStatus)

    val purchaseState
        get() = _purchaseStateFlow.asStateFlow()

    fun setPurchased(value: Boolean) {
        _purchaseStateFlow.update {
            if (value)
                PurchaseStatus.Purchased
            else
                PurchaseStatus.NotPurchased
        }
    }

    val isRussian: Boolean
        get() = preferenceAccessor.isRussian

    val isProVersion: Boolean
        get() = preferenceAccessor.isProVersion
}
