package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.flow
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutData
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import javax.inject.Inject

@HiltViewModel
class ShortcutsViewModel @Inject constructor(
    private val provider: ShortcutsProvider,
    private val preferenceAccessor: PreferenceAccessor,
    private val database: MoneyWalletDatabase,
    private val memoProcessor: MemoProcessor
) : ViewModel() {
    fun shortcuts() = flow {
        val data = provider.getShortcuts()
        val result = ArrayList<ShortcutData>()
        for (item in data) {
            val shortcut = ShortcutData(
                item.id,
                item.shortText,
                item.longText,
                TransactionUiModel(
                    date = TransactionDate(0, "", "", item.transaction.date),
                    amount = Amount.IncomeAmount(""),
                    isConfirmed = item.transaction.isConfirmed,
                    number = item.transaction.number,
                    memo = memoProcessor.processTemplates(item.transaction.memo, item.transaction.date)
                ),
                item.tags ?: emptyList()
            )
            result.add(shortcut)
        }
        emit(result)
    }
}
