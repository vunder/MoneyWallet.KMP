package ru.alexeystarchikov.moneywallet

actual fun getCurrentStore(): String = storeFlavor

private var storeFlavor = ""

fun setStoreFlavor(value: String) {
    storeFlavor = value
}
