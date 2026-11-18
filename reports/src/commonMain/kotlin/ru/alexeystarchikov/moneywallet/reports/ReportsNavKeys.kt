package ru.alexeystarchikov.moneywallet.reports

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed
import ru.alexeystarchikov.moneywallet.reports.domain.ReportRoutes

/** Registers this module's routes for saving the navigation back stack. */
@OptIn(ExperimentalSerializationApi::class)
val reportsNavKeys = SerializersModule {
    polymorphic(NavKey::class) {
        subclassesOfSealed(ReportRoutes.serializer())
    }
}
