package ru.alexeystarchikov.moneywallet.currencies

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyRoutes

/** Registers this module's routes for saving the navigation back stack. */
@OptIn(ExperimentalSerializationApi::class)
val currenciesNavKeys = SerializersModule {
    polymorphic(NavKey::class) {
        subclassesOfSealed(CurrencyRoutes.serializer())
    }
}
