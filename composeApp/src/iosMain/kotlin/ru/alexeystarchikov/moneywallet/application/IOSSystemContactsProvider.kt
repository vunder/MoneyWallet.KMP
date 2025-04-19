package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider

class IOSSystemContactsProvider : SystemContactsProvider {
    override fun getContacts(): List<String> = emptyList()
}