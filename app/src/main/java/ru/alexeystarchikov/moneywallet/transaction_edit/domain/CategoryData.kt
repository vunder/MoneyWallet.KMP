package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel

@Immutable
sealed interface CategoryData {
    data class Category(val value: CategoryUiModel) : CategoryData
    data class Transfer(val account: AccountUiModel) : CategoryData
    data class Splits(val splits: Boolean = true) : CategoryData
}
