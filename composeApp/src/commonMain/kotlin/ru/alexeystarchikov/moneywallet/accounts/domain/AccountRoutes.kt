package ru.alexeystarchikov.moneywallet.accounts.domain

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.asString
import kotlin.uuid.Uuid

@Serializable
sealed interface AccountRoutes : NavKey {
    @Serializable
    data class Edit(val accountId: String) : AccountRoutes {
        constructor(id: Uuid) : this(id.asString())
    }

    @Serializable
    data class EditGroup(val accountGroupId: String) : AccountRoutes {
        constructor(id: Uuid) : this(id.asString())
    }
}
