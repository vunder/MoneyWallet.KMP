package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.State
import ru.alexeystarchikov.moneywallet.domain.TransactionDate

/** What [TransactionEditForm] edits, with the fields that only this kind has */
sealed interface EditFormMode {
    class Transaction(
        val isRecurring: Boolean,
        val date: State<TransactionDate>,
        val onDateClick: () -> Unit,
        val onTimeClick: () -> Unit,
        val canChangeUseLocation: State<Boolean>,
        val useLocation: State<Boolean>,
        val onUseLocationChange: (Boolean) -> Unit,
        val numberText: State<String>,
        val onNumberChange: (String) -> Unit,
        val onGenerateNumber: () -> Unit
    ) : EditFormMode

    class Shortcut(
        val shortTitle: State<String>,
        val onShortTitleChange: (String) -> Unit,
        val longTitle: State<String>,
        val onLongTitleChange: (String) -> Unit
    ) : EditFormMode
}
