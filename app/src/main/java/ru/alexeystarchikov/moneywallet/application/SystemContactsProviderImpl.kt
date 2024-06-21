package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.provider.ContactsContract
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider

class SystemContactsProviderImpl(
    private val context: Context
) : SystemContactsProvider {
    override fun getContacts(): ImmutableList<String> =
        context.contentResolver.query(ContactsContract.Contacts.CONTENT_URI, null, null, null, null)
            .use { cursor ->
                val contacts = ArrayList<String>()
                val colIndex =
                    cursor?.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME) ?: -1
                if ((cursor?.count ?: 0) > 0 && colIndex >= 0) {
                    while (cursor!!.moveToNext()) {
                        cursor.getString(colIndex)?.let { name ->
                            contacts.add(name)
                        }
                    }
                }
                contacts.distinct().toImmutableList()
            }
}