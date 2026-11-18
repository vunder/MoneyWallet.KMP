package ru.alexeystarchikov.moneywallet.projection

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed
import ru.alexeystarchikov.moneywallet.helpers.asString
import kotlin.uuid.Uuid

@Serializable
internal sealed interface Routes : NavKey {
    @Serializable
    data object Projection : Routes

    @Serializable
    data class AccountProjection(val accountId: String) : Routes {
        constructor(id: Uuid) : this(id.asString())
    }
}

/** Registers this module's routes for saving the navigation back stack. */
@OptIn(ExperimentalSerializationApi::class)
val projectionNavKeys = SerializersModule {
    polymorphic(NavKey::class) {
        subclassesOfSealed(Routes.serializer())
    }
}
