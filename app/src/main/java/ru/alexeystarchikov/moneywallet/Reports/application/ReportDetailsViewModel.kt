package ru.alexeystarchikov.moneywallet.Reports.application

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigPresenter
import javax.inject.Inject

@HiltViewModel
class ReportDetailsViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val configLoader: ReportConfigLoader
) : ViewModel() {
    private val _presenter =
        savedStateHandle.getStateFlow<ReportConfigPresenter?>("presenter", null)

    fun setReport(type: ReportClassType, config: String?) =
        savedStateHandle.set("presenter", ReportConfigPresenter(type, config))

    init {
        viewModelScope.launch {
            _presenter.filterNotNull().collect {
                Log.d("", "collect ${it.type} ${it.configName}")
            }
        }
    }
}