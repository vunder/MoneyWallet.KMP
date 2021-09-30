package ru.alexeystarchikov.moneywallet.helpers

import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import java.util.*

fun createSelectionKey(position: Int, id: UUID) =
    "$position $id"

fun String.getPosition(): Int =
    this.split(" ")[0].toInt()

fun String.getId(): UUID =
    UUIDTypeConverter.toUUID(this.split(" ")[1])
