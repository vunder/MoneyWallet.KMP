package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import javax.inject.Inject

@HiltViewModel
class CashAccountDetailsViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    savedStateHandle: SavedStateHandle
) : AccountDetailsViewModel(database, savedStateHandle) {
}
