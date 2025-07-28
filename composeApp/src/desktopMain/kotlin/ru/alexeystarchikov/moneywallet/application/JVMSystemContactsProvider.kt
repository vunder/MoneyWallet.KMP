package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.runBlocking
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider

class JVMSystemContactsProvider(
    private val database: IMoneyWalletDatabase
) : SystemContactsProvider {
    override fun getContacts(): List<String> {
        val list = mutableListOf<String>()
        runBlocking {
            database.statement("SELECT DISTINCT Contact FROM `Transaction` WHERE Contact IS NOT NULL AND length(Contact) > 0 ORDER BY Contact") {
                while (step()) {
                    list.add(getText(0))
                }
            }
        }
        return list
//        GlobalBus.post(ShowSnackbarMessageEvent("Contacts are not available yet on desktop"))
//        return emptyList()
    }
}