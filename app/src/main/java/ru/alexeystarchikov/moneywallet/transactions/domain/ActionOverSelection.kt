package ru.alexeystarchikov.moneywallet.transactions.domain

sealed interface ActionOverSelection {
    data object Confirm : ActionOverSelection
    data object Delete : ActionOverSelection
    data object Duplicate : ActionOverSelection
    data object Schedule : ActionOverSelection
    data object ClearReceiver : ActionOverSelection
    data object ChangeReceiver : ActionOverSelection
    data object ChangeCategory : ActionOverSelection
    data object ClearProject : ActionOverSelection
    data object ChangeProject : ActionOverSelection
    data object ClearTags : ActionOverSelection
    data object ChangeTags : ActionOverSelection
    data object RemoveLocationData : ActionOverSelection
}
