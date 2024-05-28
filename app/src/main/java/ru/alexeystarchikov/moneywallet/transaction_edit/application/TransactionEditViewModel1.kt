package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import javax.inject.Inject

@HiltViewModel
class TransactionEditViewModel1 @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val memoProcessor: MemoProcessor
) : ViewModel() {
    private val _editMode = MutableStateFlow(false)

    val editMode = _editMode.asStateFlow()
}