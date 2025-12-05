package ru.alexeystarchikov.moneywallet.accounts.domain

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.asString
import kotlin.uuid.Uuid

@Serializable
sealed interface AccountRoutes {
    @Serializable
    data class Edit(val accountId: String) : AccountRoutes {
        constructor(id: Uuid) : this(id.asString())
    }

    @Serializable
    data class EditGroup(val accountGroupId: String) : AccountRoutes {
        constructor(id: Uuid) : this(id.asString())
    }

    @Serializable
    data class Projection(val accountId: String) : AccountRoutes {
        constructor(id: Uuid) : this(id.asString())
    }
}
