package ru.alexeystarchikov.moneywallet.application

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Contacts.CNContact
import platform.Contacts.CNContactFamilyNameKey
import platform.Contacts.CNContactGivenNameKey
import platform.Contacts.CNContactMiddleNameKey
import platform.Contacts.CNContactStore
import platform.Contacts.CNContainer
import platform.Contacts.predicateForContactsInContainerWithIdentifier
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider

class IOSSystemContactsProvider(
    private val crashLogger: CrashLogger
) : SystemContactsProvider {
    @OptIn(ExperimentalForeignApi::class)
    override fun getContacts(): List<String> {
        val store = CNContactStore.new() ?: return emptyList()
        val containers = try {
            store.containersMatchingPredicate(null, null)
        } catch (e: Throwable) {
            crashLogger.logError(e, "Error getting containers")
            return emptyList()
        } ?: return emptyList()
        val keysToFetch = listOf(
            CNContactGivenNameKey,
            CNContactFamilyNameKey,
            CNContactMiddleNameKey
        )
        val result = ArrayList<String>()
        containers
            .mapNotNull { it as? CNContainer }
            .forEach { container ->
                val predicate =
                    CNContact.predicateForContactsInContainerWithIdentifier(container.identifier)
                try {
                    val contacts =
                        store.unifiedContactsMatchingPredicate(predicate, keysToFetch, null)
                    contacts
                        ?.mapNotNull { it as? CNContact }
                        ?.forEach {
                            val nameAndMiddleName = "${it.givenName} ${it.middleName}".trim()
                            result.add("$nameAndMiddleName ${it.familyName}".trim())
                        }
                } catch (e: Throwable) {
                    Log.e(
                        "",
                        "Error getting contacts on container ${container.identifier}, ${container.name}",
                        e
                    )
                }
            }
        return result.distinct()
    }
}
