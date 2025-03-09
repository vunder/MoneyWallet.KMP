package ru.alexeystarchikov.moneywallet.domain

data class ShowSnackbarMessageEvent(
    val message: String,
    val action: String? = null,
    val onAction: () -> Unit = {}
)