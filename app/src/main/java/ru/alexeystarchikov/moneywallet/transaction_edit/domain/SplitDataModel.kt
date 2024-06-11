package ru.alexeystarchikov.moneywallet.transaction_edit.domain

enum class SplitState {
    NoChanges,
    Add,
    Edit,
    Delete
}

data class SplitDataModel(
    val state: SplitState,
    val item: SplitUiModel
)
