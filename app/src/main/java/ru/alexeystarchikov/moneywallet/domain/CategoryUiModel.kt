package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.UUID

@Immutable
sealed interface CategoryUiModel {
    val id: UUID
    val name: String
    val sourceName: String
    val fullName: String

    data class IncomeCategoryUiModel(
        override val id: UUID,
        override val name: String,
        override val sourceName: String,
        override val fullName: String
    ) : CategoryUiModel

    data class ExpenseCategoryUiModel(
        override val id: UUID,
        override val name: String,
        override val sourceName: String,
        override val fullName: String
    ) : CategoryUiModel

    data object Empty : CategoryUiModel {
        override val id: UUID = emptyGuid()
        override val name: String = ""
        override val sourceName: String = ""
        override val fullName: String = ""
    }
}
