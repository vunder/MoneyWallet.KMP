package ru.alexeystarchikov.moneywallet.helpers

fun createSelectionKey(position: Int, id: Int) =
    "$position $id"

fun String.getPosition(): Int =
    this.split(" ")[0].toInt()

fun String.getId(): Int =
    this.split(" ")[1].toInt()
