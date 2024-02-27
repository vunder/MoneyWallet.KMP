package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.ViewModelProvider
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.viewModels.TransactionEditViewModel
import javax.inject.Inject

@AndroidEntryPoint
abstract class TransactionFragmentBase : FragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    protected val viewModel: TransactionEditViewModel by activityViewModels()
}
