package ru.alexeystarchikov.moneywallet.appAbout

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper

class AppAboutViewModel : ViewModel() {
    private val _purchaseStateFlow = MutableStateFlow(PreferencesHelper.PurchaseStatus.Unknown)

    val purchaseState
        get() = _purchaseStateFlow.asStateFlow()

    fun setPurchased(value: Boolean) {
        _purchaseStateFlow.update {
            if (value)
                PreferencesHelper.PurchaseStatus.Purchased
            else
                PreferencesHelper.PurchaseStatus.NotPurchased
        }
    }
}
