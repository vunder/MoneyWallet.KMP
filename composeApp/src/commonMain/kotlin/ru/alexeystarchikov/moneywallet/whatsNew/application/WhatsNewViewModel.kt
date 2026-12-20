package ru.alexeystarchikov.moneywallet.whatsNew.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.whatsNew.domain.VersionNotes

class WhatsNewViewModel(private val service: WhatsNewService) : ViewModel() {
    private val _pending = MutableStateFlow<List<VersionNotes>>(emptyList())
    val pending: StateFlow<List<VersionNotes>> = _pending.asStateFlow()

    val history: List<VersionNotes>
        get() = service.history()

    /** Call once at app start, so that a fresh install is recognised before transactions are added. */
    fun load() = viewModelScope.launch { _pending.value = service.pending() }

    fun dismiss() {
        _pending.value = emptyList()
        viewModelScope.launch { service.markSeen() }
    }
}
