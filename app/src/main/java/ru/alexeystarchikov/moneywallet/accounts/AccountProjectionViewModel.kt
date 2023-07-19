package ru.alexeystarchikov.moneywallet.accounts

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import javax.inject.Inject

@HiltViewModel
class AccountProjectionViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
}
