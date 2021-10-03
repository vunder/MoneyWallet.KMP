package ru.alexeystarchikov.moneywallet.helpers

import java.util.*

fun createSelectionKey(position: Int, id: UUID) =
    "$position $id"

fun String.getPosition(): Int =
    this.split(" ")[0].toInt()

fun String.getId(): UUID =
    this.split(" ")[1].toUUID()
