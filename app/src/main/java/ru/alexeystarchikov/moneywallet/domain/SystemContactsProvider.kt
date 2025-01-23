package ru.alexeystarchikov.moneywallet.domain

import ru.alexeystarchikov.moneywallet.ImmutableList

interface SystemContactsProvider {
    fun getContacts(): ImmutableList<String>
}