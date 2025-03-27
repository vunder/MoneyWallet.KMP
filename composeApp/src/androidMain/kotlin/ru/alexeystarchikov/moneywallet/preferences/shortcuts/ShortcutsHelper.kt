package ru.alexeystarchikov.moneywallet.preferences.shortcuts

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Bundle
import androidx.core.net.toUri
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.helpers.toDouble
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.uuid.Uuid

object ShortcutsHelper {
    const val ID = "shortcut_ID"
    private const val HAS_INFO = "shortcut_info"
    private const val CONFIRM = "extra_confirm"
    private const val CATEGORY = "extra_category"
    private const val PROJECT = "extra_project"
    private const val RECEIVER = "extra_receiver"
    private const val MEMO = "extra_memo"
    private const val AMOUNT = "extra_amount"
    private const val ACCOUNT = "extra_account"
    private const val TAGS = "extra_tags"
    private const val CONTACT = "extra_contact"

    fun removeQrCodeScanShortcut(context: Context) {
        val shortcutManager = context.getSystemService(ShortcutManager::class.java)
        shortcutManager.removeDynamicShortcuts(listOf("qrcode_scan"))
    }

    fun installQrCodeScanShortcut(context: Context) {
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

    fun setData(intent: Intent, transaction: Transaction, tags: List<String?>?) {
        intent
            .putExtra(HAS_INFO, true)
            .putExtra(CONFIRM, transaction.isConfirmed)
        if (transaction.categoryId != null) intent.putUUID(CATEGORY, transaction.categoryId!!)
        if (transaction.receiverId != null) intent.putUUID(RECEIVER, transaction.receiverId!!)
        if (transaction.projectId != null) intent.putUUID(PROJECT, transaction.projectId!!)
        intent
            .putExtra(MEMO, transaction.memo)
            .putExtra(AMOUNT, transaction.amount.toDouble())
            .putUUID(ACCOUNT, transaction.accountId)
            .putExtra(TAGS, tags?.toTypedArray())
        if (!transaction.contact.isNullOrEmpty())
            intent.putExtra(CONTACT, transaction.contact)
    }

    fun hasData(bundle: Bundle?): Boolean = bundle?.getBoolean(HAS_INFO, false) == true

    fun getCategoryId(bundle: Bundle): Uuid? =
        if (bundle.containsKey(CATEGORY)) bundle.getUUID(CATEGORY) else null

    fun getReceiverId(bundle: Bundle): Uuid? =
        if (bundle.containsKey(RECEIVER)) bundle.getUUID(RECEIVER) else null

    fun getProjectId(bundle: Bundle): Uuid? =
        if (bundle.containsKey(PROJECT)) bundle.getUUID(PROJECT) else null

    fun getAccountId(bundle: Bundle): Uuid = bundle.getUUID(ACCOUNT)

    fun getConfirmed(bundle: Bundle): Boolean = bundle.getBoolean(CONFIRM, false)

    fun getMemo(bundle: Bundle): String? = bundle.getString(MEMO, null)

    fun getAmount(bundle: Bundle): BigDecimal =
        BigDecimal.fromDouble(bundle.getDouble(AMOUNT, 0.0))

    fun getTags(bundle: Bundle): List<String>? = bundle.getStringArray(TAGS)?.toList()

    fun getContact(bundle: Bundle): String? = bundle.getString(CONTACT, null)
}
