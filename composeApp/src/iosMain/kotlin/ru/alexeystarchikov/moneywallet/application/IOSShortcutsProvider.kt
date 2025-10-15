package ru.alexeystarchikov.moneywallet.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationShortcutItem
import platform.UIKit.shortcutItems
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.convertToString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.helpers.zero
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsInfo
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import kotlin.time.Clock

class IOSShortcutsProvider : ShortcutsProvider {
    private fun getSystemShortcuts() =
        (UIApplication.sharedApplication.shortcutItems as List<UIApplicationShortcutItem>?)
            ?: emptyList()

    override fun shortcutsSupported(): Boolean = true
    override fun pinningSupported(): Boolean = false

    override fun getShortcuts(): List<ShortcutsInfo> {
        val shortcutItems = getSystemShortcuts()
        return shortcutItems.map { item ->
            val (id, transaction, tags) = unpack(
                item.userInfo
                    ?.map { (it.key?.toString() ?: "") to (it.value?.toString() ?: "") }
                    ?.toMap() ?: emptyMap()
            )
            Log.d(
                "IOSShortcutsProvider",
                "getShortcuts id=$id ${item.localizedTitle} ${item.userInfo}"
            )
            ShortcutsInfo(
                id,
                item.localizedTitle,
                item.localizedSubtitle ?: item.localizedTitle,
                transaction,
                tags
            )
        }
    }

    override fun getById(id: String): ShortcutsInfo? {
        val shortcutItems = getSystemShortcuts()
        val shortcut = shortcutItems.find { it.userInfo?.get("id")?.toString() == id }
            ?: return null
        val (_, transaction, tags) = unpack(shortcut.userInfo?.map {
            (it.key?.toString() ?: "") to (it.value?.toString() ?: "")
        }?.toMap() ?: emptyMap())
        return shortcut.let {
            ShortcutsInfo(
                id,
                it.localizedTitle,
                it.localizedSubtitle ?: it.localizedTitle,
                transaction,
                tags
            )
        }
    }

    override fun canAddMoreShortcuts(): Boolean =
        (UIApplication.sharedApplication.shortcutItems?.size ?: 0) < 3

    override fun pin(id: String) {
    }

    override fun add(
        shortText: String,
        longText: String,
        transaction: Transaction,
        tags: List<String?>?
    ): String {
        val id = Clock.System.now().toEpochMilliseconds().toString()
        val url = "mwapp://${
            TransactionEditScreen.EditorScreen.fromShortcut(
                id,
                transaction,
                tags
            )
        }"
        val item = createShortcut(shortText, longText, pack(id, transaction, tags, url))
        Log.d("IOSShortcutsProvider", "add item userInfo=${item.userInfo}")
        UIApplication.sharedApplication.shortcutItems = getSystemShortcuts() + item
        return id
    }

    override fun update(
        id: String,
        shortText: String,
        longText: String,
        transaction: Transaction,
        tags: List<String?>?
    ) {
        val shortcutItems = getSystemShortcuts().toMutableList()
        val index = shortcutItems.indexOfFirst { it.userInfo?.get("id")?.toString() == id }
        if (index < 0)
            return

        val url = "mwapp://${
            TransactionEditScreen.EditorScreen.fromShortcut(
                id,
                transaction,
                tags
            )
        }"
        val updatedShortcut = updateShortcut(
            shortcutItems[index],
            shortText,
            longText,
            pack(id, transaction, tags, url)
        )
        TransactionEditScreen.EditorScreen
        shortcutItems[index] = updatedShortcut
        UIApplication.sharedApplication.shortcutItems = shortcutItems
    }

    override fun remove(id: String) {
        val shortcutItems = getSystemShortcuts()
        val itemToRemove = shortcutItems.find { it.userInfo?.get("id")?.toString() == id }
        UIApplication.sharedApplication.shortcutItems = shortcutItems - itemToRemove
    }

    override fun installQrCodeScanShortcut() {
//        TODO("Not yet implemented")
    }

    override fun removeQrCodeScanShortcut() {
//        TODO("Not yet implemented")
    }

    private fun pack(
        id: String,
        transaction: Transaction,
        tags: List<String?>?,
        url: String
    ): Map<String, String> =
        listOf(
            "id" to id,
            "confirm" to transaction.isConfirmed.toString(),
            "category" to transaction.categoryId?.asString(),
            "receiver" to transaction.receiverId?.asString(),
            "project" to transaction.projectId?.asString(),
            "memo" to transaction.memo,
            "amount" to transaction.amount.convertToString(),
            "account" to transaction.accountId.asString(),
            "contact" to transaction.contact,
            "number" to transaction.number,
            "tags" to tags?.joinToString("|"),
            "url" to url
        )
            .map { it.first to (it.second ?: "") }
            .filter { it.second.isNotBlank() }
            .toMap()

    private fun unpack(
        data: Map<String, String>
    ): Triple<String, Transaction, List<String>?> {
        val id = data["id"] ?: ""
        val transaction = Transaction(
            isConfirmed = data["confirm"].toBoolean(),
            receiverId = data["receiver"]?.toUUID(),
            categoryId = data["category"]?.toUUID(),
            projectId = data["project"]?.toUUID(),
            memo = data["memo"],
            amount = data["amount"]?.convertToBigDecimal() ?: BigDecimal.zero(),
            accountId = data["account"]?.toUUID() ?: emptyGuid(),
            contact = data["contact"],
            number = data["number"]
        )
        val tags = data["tags"]?.split("|")

        return Triple(id, transaction, tags)
    }
}

lateinit var createShortcut: (title: String, subtitle: String, data: Map<String, String>) -> UIApplicationShortcutItem
lateinit var updateShortcut: (shortcut: UIApplicationShortcutItem, title: String, subtitle: String, data: Map<String, String>) -> UIApplicationShortcutItem
