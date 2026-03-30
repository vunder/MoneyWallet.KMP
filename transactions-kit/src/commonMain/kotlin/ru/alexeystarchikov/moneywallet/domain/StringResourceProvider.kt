package ru.alexeystarchikov.moneywallet.domain

import org.jetbrains.compose.resources.StringResource

interface StringResourceProvider {
    suspend fun get(resource: StringResource): String
    suspend fun get(resource: StringResource, vararg args: Any): String
}
