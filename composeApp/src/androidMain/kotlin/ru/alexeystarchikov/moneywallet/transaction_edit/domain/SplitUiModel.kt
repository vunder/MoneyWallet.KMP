package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.ProjectUiModel
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Immutable
data class SplitUiModel(
    val id: Uuid,
    val category: CategoryUiModel = CategoryUiModel.Empty,
    val project: ProjectUiModel? = null,
    val amount: Amount,
    val memo: String = ""
)