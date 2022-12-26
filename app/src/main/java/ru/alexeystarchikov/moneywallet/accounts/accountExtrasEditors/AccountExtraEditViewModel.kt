package ru.alexeystarchikov.moneywallet.accounts.accountExtrasEditors

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper

abstract class AccountExtraEditViewModel : ViewModel() {
    private var _additionalInfo: String? = null
    private var _additionalInfoFlow = MutableSharedFlow<String?>()

    val info = _additionalInfoFlow.asSharedFlow()

    fun setAdditionalInfo(value: String?) {
        _additionalInfo = value
        viewModelScope.launch {
            refresh(_additionalInfo)
        }
    }

    fun <T> setAdditionalValue(name: String?, value: T) {
        val info = AccountHelper.setValue(_additionalInfo, name, value)
        if (info != _additionalInfo) {
            _additionalInfo = info
            viewModelScope.launch {
                _additionalInfoFlow.emit(info)
            }
        }
    }

    protected abstract suspend fun refresh(info: String?)
}
