package ru.alexeystarchikov.moneywallet.data.source.location

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.domain.Location

class JVMLocationObserver : ru.alexeystarchikov.moneywallet.domain.LocationObserver {
    override val locations: Flow<Location?>
        get() = TODO("Not yet implemented")
    override var checkLastKnowLocation: Boolean
        get() = TODO("Not yet implemented")
        set(value) {}
}