package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(private val database: MoneyWalletDatabase) : ViewModel() {
}
