package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import javax.inject.Inject

class CalendarViewModel @Inject constructor(private val database: MoneyWalletDatabase) : ViewModel() {
}
