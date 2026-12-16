package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.persistentListOf

/** One slice of the Dashboard categories pie (#81). [name] null = "Other"; [share] of the period's expenses (0..1). */
@Immutable
data class CategorySliceUiModel(
    val name: String?,
    val amountText: String,
    val share: Float
)

/** Categories pie: slices (top 4 + "Other") and the period's expense total shown in the centre. */
@Immutable
data class CategoriesPieUiState(
    val slices: ImmutableList<CategorySliceUiModel> = persistentListOf(),
    val totalText: String = ""
) {
    companion object {
        val Empty = CategoriesPieUiState()
    }
}
