package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import javax.inject.Inject

@HiltViewModel
class ScheduledTransactionEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    database: MoneyWalletDatabase,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    appPreferenceAccessor: ApplicationPreferenceAccessor,
    locationObserver: LocationObserver,
    categoryUiModelFactory: CategoryUiModelFactory,
    splitDataModelFactory: SplitDataModelFactory,
    contactsReader: SystemContactsProvider,
    private val memoProcessor: MemoProcessor
) : TransactionEditViewModel1(
    savedStateHandle,
    database,
    transactionPreferenceAccessor,
    appPreferenceAccessor,
    locationObserver,
    categoryUiModelFactory,
    splitDataModelFactory,
    contactsReader
) {
}