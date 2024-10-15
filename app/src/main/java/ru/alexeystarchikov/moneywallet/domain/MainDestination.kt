package ru.alexeystarchikov.moneywallet.domain

sealed interface  MainDestination {
    data object MainScreen:MainDestination
    data object LoginScreen:MainDestination
}