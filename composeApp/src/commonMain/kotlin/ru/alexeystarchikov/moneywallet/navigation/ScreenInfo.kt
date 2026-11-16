package ru.alexeystarchikov.moneywallet.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/** Analytics screen name and properties of a back stack entry. */
data class ScreenInfo(val route: String, val arguments: Map<String, String>)

@OptIn(ExperimentalSerializationApi::class)
private val argumentsJson = Json {
    encodeDefaults = true
    explicitNulls = true
    serializersModule = navSavedStateConfig.serializersModule
}

/**
 * Builds the same route pattern Navigation 2 generated for a type-safe route (serial name,
 * `/{arg}` for arguments without default, `?arg={arg}&...` for arguments with default) and
 * the argument values as strings, so analytics screen names did not change with Navigation 3.
 */
@OptIn(ExperimentalSerializationApi::class)
fun screenInfo(key: NavKey): ScreenInfo {
    val serializer = navSavedStateConfig.serializersModule.getPolymorphic(NavKey::class, key)
        ?: return ScreenInfo(key::class.simpleName ?: "", emptyMap())
    val descriptor = serializer.descriptor

    val path = StringBuilder(descriptor.serialName)
    val query = mutableListOf<String>()
    for (index in 0 until descriptor.elementsCount) {
        val name = descriptor.getElementName(index)
        if (descriptor.isElementOptional(index))
            query += "$name={$name}"
        else
            path.append("/{").append(name).append('}')
    }
    val route = if (query.isEmpty()) path.toString() else "$path?${query.joinToString("&")}"

    val arguments = argumentsJson.encodeToJsonElement(serializer, key).jsonObject
        .mapValues { (_, value) ->
            when (value) {
                is JsonNull -> "null"
                is JsonPrimitive -> value.content
                else -> value.toString()
            }
        }

    return ScreenInfo(route, arguments)
}
