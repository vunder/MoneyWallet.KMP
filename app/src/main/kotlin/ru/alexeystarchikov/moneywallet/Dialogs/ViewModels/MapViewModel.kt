package ru.alexeystarchikov.moneywallet.Dialogs.ViewModels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.domain.entity.MobileServiceType
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import javax.inject.Inject

class MapViewModel @Inject internal constructor(private val selectMobileServiceType: SelectMobileServiceType) : ViewModel() {
    private val _mobileServiceType = MutableLiveData<Result<MobileServiceType>>()

    val mobileServiceType: LiveData<Result<MobileServiceType>> = _mobileServiceType

    init {
        selectMobileServiceType(SelectMobileServiceType.Case.Map)
                .toSingle()
                .subscribe({
                    _mobileServiceType.postValue(Result.success(it))
                }, {
                    _mobileServiceType.postValue(Result.failure(it))
                })
    }
}
