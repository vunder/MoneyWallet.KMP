package ru.alexeystarchikov.moneywallet.calendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(private val database: MoneyWalletDatabase) : ViewModel() {
    val state by mutableStateOf(CalendarUiState())
}
