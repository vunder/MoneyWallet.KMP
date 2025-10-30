package ru.alexeystarchikov.moneywallet.domain

interface SystemContactsProvider {
    fun getContacts(): List<String>
}