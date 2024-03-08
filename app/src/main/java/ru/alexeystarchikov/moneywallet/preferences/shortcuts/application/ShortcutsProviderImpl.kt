package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import android.app.PendingIntent
import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.os.Build
import androidx.annotation.RequiresApi
import dagger.hilt.android.qualifiers.ApplicationContext
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.preferences.ShortcutsHelper
import ru.alexeystarchikov.moneywallet.preferences.ShortcutsInfo
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import javax.inject.Inject

class ShortcutsProviderImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : ShortcutsProvider {
    override fun getShortcuts(): List<ShortcutsInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 && id.isNotBlank()) {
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            val shortcutManager = context.getSystemService(ShortcutManager::class.java)
            if (shortcutManager != null) {
                val staticCount = shortcutManager.manifestShortcuts.count { it.isEnabled }
                return (shortcutManager.maxShortcutCountPerActivity - staticCount) > shortcutManager.dynamicShortcuts.size
            }
        }
        return true
    }

    override fun pin(shortcutInfo: ShortcutsInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val info = ShortcutsHelper.transactionToShortcut(
                context,
                shortcutInfo.id,
                shortcutInfo.shortText,
                shortcutInfo.longText,
                shortcutInfo.transaction,
                shortcutInfo.tags
            )
            val shortcutManager = context.getSystemService(ShortcutManager::class.java)
            pinShortcut(shortcutManager, info)
        }
    }

    override fun remove(id: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return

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
}
