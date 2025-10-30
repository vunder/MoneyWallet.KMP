package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow

interface LocationObserver {
    val locations: Flow<Location?>
    var checkLastKnowLocation: Boolean
}