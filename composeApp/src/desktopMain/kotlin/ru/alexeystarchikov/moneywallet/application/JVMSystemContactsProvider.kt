package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider

class JVMSystemContactsProvider : SystemContactsProvider {
    override fun getContacts(): List<String> {
        TODO("Not yet implemented")
    }
}