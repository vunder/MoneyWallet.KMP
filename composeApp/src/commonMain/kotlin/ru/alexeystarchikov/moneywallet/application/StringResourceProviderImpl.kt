package ru.alexeystarchikov.moneywallet.application

import org.jetbrains.compose.resources.StringResource
import ru.alexeystarchikov.moneywallet.domain.StringResourceProvider

class StringResourceProviderImpl : StringResourceProvider {
    override suspend fun get(resource: StringResource): String =
        org.jetbrains.compose.resources.getString(resource)

    override suspend fun get(resource: StringResource, vararg args: Any): String =
        org.jetbrains.compose.resources.getString(resource, args)
}