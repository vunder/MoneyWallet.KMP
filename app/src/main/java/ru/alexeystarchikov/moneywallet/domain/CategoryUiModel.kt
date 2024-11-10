package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Immutable
import com.benasher44.uuid.Uuid
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid

@Immutable
sealed interface CategoryUiModel {
    val id: Uuid
    val name: String
    val sourceName: String
    val fullName: String

    data class IncomeCategoryUiModel(
        override val id: Uuid,
        override val name: String,
        override val sourceName: String,
        override val fullName: String
    ) : CategoryUiModel

    data class ExpenseCategoryUiModel(
        override val id: Uuid,
        override val name: String,
        override val sourceName: String,
        override val fullName: String
    ) : CategoryUiModel

    data object Empty : CategoryUiModel {
        override val id: Uuid = emptyGuid()
        override val name: String = ""
        override val sourceName: String = ""
        override val fullName: String = ""
    }
}
