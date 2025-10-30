package ru.alexeystarchikov.moneywallet.application

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import androidx.core.net.toUri
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.ShortcutsHelper
import ru.alexeystarchikov.moneywallet.helpers.ShortcutsHelper.ID
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsInfo
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditScreen
import java.util.Calendar
import java.util.Locale

class AndroidShortcutsProvider(
    private val context: Context
) : ShortcutsProvider {
    override fun shortcutsSupported(): Boolean = true
    override fun pinningSupported(): Boolean = true

    override fun getShortcuts(): List<ShortcutsInfo> =
        if (shortcutsSupported()) {
            val shortcutManager = context.getSystemService(ShortcutManager::class.java)
            shortcutManager.dynamicShortcuts.filter { it.id != "qrcode_scan" }
                .mapNotNull { shortcutInfo ->
                    val intent = shortcutInfo.intent
                    if (intent?.extras == null || !ShortcutsHelper.hasData(intent.extras)) return@mapNotNull null
                    val bundle = intent.extras!!
                    val transaction = Transaction(
                        isConfirmed = ShortcutsHelper.getConfirmed(bundle),
                        categoryId = ShortcutsHelper.getCategoryId(bundle),
                        receiverId = ShortcutsHelper.getReceiverId(bundle),
                        projectId = ShortcutsHelper.getProjectId(bundle),
                        memo = ShortcutsHelper.getMemo(bundle),
                        amount = ShortcutsHelper.getAmount(bundle),
                        accountId = ShortcutsHelper.getAccountId(bundle),
                        contact = ShortcutsHelper.getContact(bundle)
                    )
                    ShortcutsInfo(
                        shortcutInfo.id,
                        shortcutInfo.shortLabel.toString(),
                        shortcutInfo.longLabel?.ifBlank { null }?.toString(),
                        transaction,
                        ShortcutsHelper.getTags(bundle)
                    )
                }
        } else {
            emptyList()
        }

    override fun getById(id: String): ShortcutsInfo? =
        if (shortcutsSupported() && id.isNotBlank()) {
            val shortcutManager = context.getSystemService(ShortcutManager::class.java)
            shortcutManager.dynamicShortcuts.firstOrNull { it.id == id }
                ?.let { shortcutInfo ->
                    val intent = shortcutInfo.intent
                    if (intent?.extras == null || !ShortcutsHelper.hasData(intent.extras)) return@let null
                    val bundle = intent.extras!!
                    val transaction = Transaction(
                        isConfirmed = ShortcutsHelper.getConfirmed(bundle),
                        categoryId = ShortcutsHelper.getCategoryId(bundle),
                        receiverId = ShortcutsHelper.getReceiverId(bundle),
                        projectId = ShortcutsHelper.getProjectId(bundle),
                        memo = ShortcutsHelper.getMemo(bundle),
                        amount = ShortcutsHelper.getAmount(bundle),
                        accountId = ShortcutsHelper.getAccountId(bundle),
                        contact = ShortcutsHelper.getContact(bundle)
                    )
                    ShortcutsInfo(
                        shortcutInfo.id,
                        shortcutInfo.shortLabel.toString(),
                        shortcutInfo.longLabel.toString(),
                        transaction,
                        ShortcutsHelper.getTags(bundle)
                    )
                }
        } else {
            null
        }

    override fun canAddMoreShortcuts(): Boolean {
        if (shortcutsSupported()) {
            val shortcutManager = context.getSystemService(ShortcutManager::class.java)
            if (shortcutManager != null) {
                val staticCount = shortcutManager.manifestShortcuts.count { it.isEnabled }
                return (shortcutManager.maxShortcutCountPerActivity - staticCount) > shortcutManager.dynamicShortcuts.size
            }
        }
        return false
    }

    override fun pin(id: String) {
        if (!pinningSupported()) return

        val shortcutManager = context.getSystemService(ShortcutManager::class.java)
        val shortcut = shortcutManager.dynamicShortcuts.firstOrNull { it.id == id } ?: return
        pinShortcut(shortcutManager, shortcut)
    }

    override fun add(
        shortText: String,
        longText: String?,
        transaction: Transaction,
        tags: List<String?>?
    ): String {
        if (!shortcutsSupported()) return ""

        val id = Calendar.getInstance(Locale.getDefault()).time.time.toString()
        val info = transactionToShortcut(context, id, shortText, longText, transaction, tags)
        val shortcutManager = context.getSystemService(ShortcutManager::class.java)
        shortcutManager.addDynamicShortcuts(listOf(info))

        return id
    }

    override fun update(
        id: String,
        shortText: String,
        longText: String?,
        transaction: Transaction,
        tags: List<String?>?
    ) {
        if (!shortcutsSupported()) return

        val info = transactionToShortcut(context, id, shortText, longText, transaction, tags)
        val shortcutManager = context.getSystemService(ShortcutManager::class.java)
        shortcutManager.updateShortcuts(listOf(info))
    }

    override fun remove(id: String) {
        if (!shortcutsSupported()) return

        val shortcutManager = context.getSystemService(ShortcutManager::class.java) ?: return
        shortcutManager.removeDynamicShortcuts(listOf(id))
        if (shortcutManager.pinnedShortcuts.find { it.id == id } != null)
            shortcutManager.disableShortcuts(listOf(id))
    }

    private fun pinShortcut(shortcutManager: ShortcutManager, info: ShortcutInfo) {
        if (!shortcutManager.isRequestPinShortcutSupported)
            return
        val pinnedShortcutCallbackIntent = shortcutManager.createShortcutResultIntent(info)
        val successCallback =
            PendingIntent.getBroadcast(
                context,
                11111,
                pinnedShortcutCallbackIntent,
                PendingIntent.FLAG_IMMUTABLE
            )
        shortcutManager.requestPinShortcut(info, successCallback.intentSender)
    }

    private fun transactionToShortcut(
        context: Context,
        id: String,
        shortText: String,
        longText: String?,
        transaction: Transaction,
        tags: List<String?>?
    ): ShortcutInfo {
        val browserIntent = Intent(
            Intent.ACTION_VIEW,
            "mwapp://${
                TransactionEditScreen.EditorScreen.fromShortcut(
                    id,
                    transaction,
                    tags
                )
            }".toUri()
        ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }

        ShortcutsHelper.setData(browserIntent, transaction, tags)
        browserIntent.putExtra(ID, id)

        val builder = ShortcutInfo.Builder(context, id)
            .setShortLabel(shortText)
        if (!longText.isNullOrBlank())
            builder.setLongLabel(longText)
        return builder
            .setIcon(Icon.createWithResource(context, R.drawable.ic_add_shortcut_24dp))
            .setIntent(browserIntent)
            .build()
    }

    override fun installQrCodeScanShortcut() {
        val shortcutManager = context.getSystemService(ShortcutManager::class.java)
        if (shortcutManager.dynamicShortcuts.find { it.id == "qrcode_scan" } != null)
            return

        val intent = Intent(Intent.ACTION_VIEW)
            .setPackage(BuildKonfig.APPLICATION_ID)
            .setClass(context, MainActivity::class.java)
        intent.data = "SCAN_QR_CODE".toUri()
        intent.putExtra(ID, "qrcode_scan")
        val shortcutInfo = ShortcutInfo.Builder(context, "qrcode_scan")
            .setShortLabel(context.getString(R.string.qrcode_scan))
            .setLongLabel(context.getString(R.string.qrcode_scan))
            .setIcon(
                Icon.createWithResource(
                    context,
                    R.drawable.qrcode_scan_shortcut_24dp
                )
            )
            .setIntent(intent)
            .build()
        shortcutManager?.addDynamicShortcuts(listOf(shortcutInfo))
    }

    override fun removeQrCodeScanShortcut() {
        val shortcutManager = context.getSystemService(ShortcutManager::class.java)
        shortcutManager.removeDynamicShortcuts(listOf("qrcode_scan"))
    }
}
