package ru.alexeystarchikov.moneywallet.extensions

fun List<String>.encodeTags(): String =
    this.joinToString("|")

fun String.decodeTags(): List<String> = this.split("|").filter { it.isNotEmpty() }
