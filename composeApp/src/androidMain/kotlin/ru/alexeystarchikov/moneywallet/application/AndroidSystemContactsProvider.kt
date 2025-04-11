package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.provider.ContactsContract
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider

class AndroidSystemContactsProvider(
    private val context: Context
) : SystemContactsProvider {
    override fun getContacts(): List<String> =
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
                contacts.distinct()
            }
}