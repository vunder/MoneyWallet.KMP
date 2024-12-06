package ru.alexeystarchikov.moneywallet.transaction_edit

import androidx.compose.runtime.Immutable
import com.benasher44.uuid.Uuid
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel

@Immutable
data class CategoryAndAccountSelectorModel(
    val categories: ImmutableList<CategoryUiModel>,
    val topFrequentCategories: ImmutableList<CategoryUiModel>,
    val accounts: ImmutableList<AccountUiModel>,
    val activateCategorySearch: Boolean,
    val lastUsedCategoryId: Uuid?,
    val lastUsedTransferAccountId: Uuid?
)

val EmptyCategoryAndAccountSelectorModel = CategoryAndAccountSelectorModel(
    persistentListOf(),
    persistentListOf(),
    persistentListOf(),
    false,
    null,
    null
)