package ru.alexeystarchikov.moneywallet.data.source.location

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import ru.alexeystarchikov.moneywallet.domain.Location

class JVMLocationObserver : ru.alexeystarchikov.moneywallet.domain.LocationObserver {
    override val locations: Flow<Location?>
        get() = emptyFlow()
    override var checkLastKnowLocation: Boolean
        get() = false
        set(value) {}
}