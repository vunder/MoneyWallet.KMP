package ru.alexeystarchikov.moneywallet.transactions.domain

sealed interface ActionOverSelection {
    data object ChangeReceiver : ActionOverSelection
    data object ChangeCategory : ActionOverSelection
    data object ChangeProject : ActionOverSelection
    data object RemoveLocationData : ActionOverSelection
}
