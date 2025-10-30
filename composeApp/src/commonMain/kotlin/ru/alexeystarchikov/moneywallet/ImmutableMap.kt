package ru.alexeystarchikov.moneywallet

import androidx.compose.runtime.Immutable
import kotlin.jvm.JvmInline

@JvmInline
@Immutable
value class ImmutableMap<K, V>(val data: Map<K, V>) : Map<K, V> by data

fun<K, V> Map<K, V>.toImmutableMap() = ImmutableMap(this)

//fun<T> persistentListOf() = ImmutableList(listOf<T>())
fun<K, V> persistentMapOf(vararg elements: Pair<K, V>) =
    if (elements.isNotEmpty()) ImmutableMap(elements.toMap()) else ImmutableMap(emptyMap())