package ru.alexeystarchikov.moneywallet.projection

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.asString
import kotlin.uuid.Uuid

internal class Routes {
    @Serializable
    data object Projection

    @Serializable
    data class AccountProjection(val accountId: String) {
        constructor(id: Uuid) : this(id.asString())
    }
}
