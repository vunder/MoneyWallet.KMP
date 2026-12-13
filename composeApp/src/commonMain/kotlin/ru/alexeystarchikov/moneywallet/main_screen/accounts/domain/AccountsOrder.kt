package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import ru.alexeystarchikov.moneywallet.models.Account
import kotlin.math.max
import kotlin.math.min
import kotlin.uuid.Uuid

/** Applies the user's accounts order: each listed id moves to its index; unknown ids are ignored. */
fun List<Account>.orderedBy(order: List<Uuid>): List<Account> {
    if (order.isEmpty()) return this
    val accounts = toMutableList()
    for ((index, id) in order.withIndex()) {
        accounts.find { it.id == id }?.let {
            val newIndex = max(0, min(index, accounts.size - 1))
            accounts.remove(it)
            accounts.add(newIndex, it)
        }
    }
    return accounts
}
