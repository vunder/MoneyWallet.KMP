package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import androidx.compose.runtime.Immutable
import com.benasher44.uuid.Uuid
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.ProjectUiModel

@Immutable
data class SplitUiModel(
    val id: Uuid,
    val category: CategoryUiModel = CategoryUiModel.Empty,
    val project: ProjectUiModel? = null,
    val amount: Amount,
    val memo: String = ""
)