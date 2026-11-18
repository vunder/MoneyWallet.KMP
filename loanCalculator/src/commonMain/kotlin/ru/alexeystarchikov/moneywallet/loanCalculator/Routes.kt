package ru.alexeystarchikov.moneywallet.loanCalculator

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

@Serializable
internal sealed interface Routes : NavKey {
    @Serializable
    data object LoanCalculator : Routes
}

/** Registers this module's routes for saving the navigation back stack. */
@OptIn(ExperimentalSerializationApi::class)
val loanCalculatorNavKeys = SerializersModule {
    polymorphic(NavKey::class) {
        subclassesOfSealed(Routes.serializer())
    }
}
