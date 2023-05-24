package ru.alexeystarchikov.moneywallet.viewModels

import android.os.Bundle
import androidx.lifecycle.AbstractSavedStateViewModelFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.savedstate.SavedStateRegistryOwner
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.services.TimeService
import javax.inject.Inject

class AccountDetailsViewModelFactory @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val timeService: TimeService,
    owner: SavedStateRegistryOwner,
    args: Bundle? = null
) : AbstractSavedStateViewModelFactory(owner, args) {
    override fun <T : ViewModel> create(
        key: String,
        modelClass: Class<T>,
        handle: SavedStateHandle
    ): T {
        return when (modelClass) {
            BankAccountAccountDetailsViewModel::class.java -> BankAccountAccountDetailsViewModel(
                database,
                handle
            )

            CashAccountDetailsViewModel::class.java -> CashAccountDetailsViewModel(database, handle)
            CreditCardAccountDetailsViewModel::class.java -> CreditCardAccountDetailsViewModel(
                timeService,
                database,
                handle
            )

            DebitCardAccountDetailsViewModel::class.java -> DebitCardAccountDetailsViewModel(
                database,
                handle
            )

            DepositAccountDetailsViewModel::class.java -> DepositAccountDetailsViewModel(
                timeService,
                database,
                handle
            )

            else -> AccountDetailsViewModel(database, handle)
        } as T
    }
}
