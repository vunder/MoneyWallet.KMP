package ru.alexeystarchikov.moneywallet.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider

class JVMSystemContactsProvider : SystemContactsProvider {
    override fun getContacts(): List<String> {
        GlobalBus.post(ShowSnackbarMessageEvent("Contacts are not available yet on desktop"))
        return emptyList()
    }
}