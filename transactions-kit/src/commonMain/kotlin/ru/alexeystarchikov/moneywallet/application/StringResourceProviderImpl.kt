package ru.alexeystarchikov.moneywallet.application

import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import ru.alexeystarchikov.moneywallet.domain.StringResourceProvider

class StringResourceProviderImpl : StringResourceProvider {
    override suspend fun get(resource: StringResource): String =
        getString(resource)

    override suspend fun get(resource: StringResource, vararg args: Any): String =
        getString(resource, args)
}
