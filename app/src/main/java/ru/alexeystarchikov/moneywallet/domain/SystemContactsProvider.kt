package ru.alexeystarchikov.moneywallet.domain

import kotlinx.collections.immutable.ImmutableList

interface SystemContactsProvider {
    fun getContacts(): ImmutableList<String>
}