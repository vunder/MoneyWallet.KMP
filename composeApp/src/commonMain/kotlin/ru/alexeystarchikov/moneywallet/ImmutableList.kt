package ru.alexeystarchikov.moneywallet

import androidx.compose.runtime.Immutable
import kotlin.jvm.JvmInline

@JvmInline
@Immutable
value class ImmutableList<T>(val data: List<T>) : List<T> by data

fun <T> List<T>.toImmutableList() = ImmutableList(this)

//fun<T> persistentListOf() = ImmutableList(listOf<T>())
fun <T> persistentListOf(vararg elements: T) =
    if (elements.isNotEmpty()) ImmutableList(elements.asList()) else ImmutableList(emptyList())