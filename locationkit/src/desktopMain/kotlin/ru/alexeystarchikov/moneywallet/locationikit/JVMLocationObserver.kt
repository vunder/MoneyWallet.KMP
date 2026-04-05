package ru.alexeystarchikov.moneywallet.locationikit

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.domain.Location
import ru.alexeystarchikov.moneywallet.domain.LocationObserver

internal class JVMLocationObserver : LocationObserver {
    override val locations: Flow<Location?>
        get() = flowOf(null)
    override var checkLastKnowLocation: Boolean
        get() = false
        set(value) {}
}
