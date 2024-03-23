package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Build
import androidx.annotation.RequiresApi
import dagger.hilt.android.qualifiers.ApplicationContext
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.ShortcutsHelper
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsInfo
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

class ShortcutsProviderImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : ShortcutsProvider {
    override fun shortcutsSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1
    override fun pinningSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O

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
                        shortcutInfo.longLabel.toString(),
                        transaction,
                        ShortcutsHelper.getTags(bundle)
                    )
                }
        } else {
            TODO("VERSION.SDK_INT < N_MR1")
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
        longText: String,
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
        longText: String,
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

    @RequiresApi(Build.VERSION_CODES.O)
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

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    fun transactionToShortcut(
        context: Context,
        id: String,
        shortText: String,
        longText: String,
        transaction: Transaction,
        tags: List<String?>?
    ): ShortcutInfo {
        val intent = Intent(Intent.ACTION_VIEW)
            .setPackage(BuildConfig.APPLICATION_ID)
            .setClass(context, TransactionActivity::class.java)
        ShortcutsHelper.setData(intent, transaction, tags)
        intent.putExtra(ShortcutsHelper.ID, id)
        return ShortcutInfo.Builder(context, id)
            .setShortLabel(shortText)
            .setLongLabel(longText)
            .setIcon(Icon.createWithResource(context, R.drawable.ic_add_shortcut_24dp))
            .setIntent(intent)
            .build()
    }
}
