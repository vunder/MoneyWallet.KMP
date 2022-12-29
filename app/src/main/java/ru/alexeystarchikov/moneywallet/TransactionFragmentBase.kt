package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import androidx.lifecycle.ViewModelProvider
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.viewModels.TransactionEditViewModel
import ru.alexeystarchikov.moneywallet.dagger.App
import javax.inject.Inject

@AndroidEntryPoint
abstract class TransactionFragmentBase : FragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    protected lateinit var viewModel: TransactionEditViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel = ViewModelProvider(requireActivity(), viewModelFactory)[TransactionEditViewModel::class.java]
    }
}
