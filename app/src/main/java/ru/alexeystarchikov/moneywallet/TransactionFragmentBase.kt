package ru.alexeystarchikov.moneywallet

import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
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
