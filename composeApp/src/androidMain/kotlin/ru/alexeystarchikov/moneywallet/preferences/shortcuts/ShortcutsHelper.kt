package ru.alexeystarchikov.moneywallet.preferences.shortcuts

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Bundle
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import androidx.core.net.toUri

@OptIn(ExperimentalUuidApi::class)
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
            .setPackage(BuildConfig.APPLICATION_ID)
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

    fun migrateUUID(intent: Intent, database: MoneyWalletDatabase) {
        if (intent.hasExtra(ACCOUNT)) {
            val id = try {
                intent.getIntExtra(ACCOUNT, 0)
            } catch (e: ClassCastException) {
                -1
            }
            if (id < 0)
                return

            intent.removeExtra(ACCOUNT)
            database.idReferenceDao.get("Account", id)?.let { uuid ->
                intent.putUUID(ACCOUNT, uuid.toUUID())
            }
        }
        if (intent.hasExtra(RECEIVER)) {
            val id = intent.getIntExtra(RECEIVER, 0)
            intent.removeExtra(RECEIVER)
            database.idReferenceDao.get("Receiver", id)?.let { uuid ->
                intent.putUUID(RECEIVER, uuid.toUUID())
            }
        }
        if (intent.hasExtra(CATEGORY)) {
            val id = intent.getIntExtra(CATEGORY, 0)
            intent.removeExtra(CATEGORY)
            database.idReferenceDao.get("Category", id)?.let { uuid ->
                intent.putUUID(CATEGORY, uuid.toUUID())
            }
        }
        if (intent.hasExtra(PROJECT)) {
            val id = intent.getIntExtra(PROJECT, 0)
            intent.removeExtra(PROJECT)
            database.idReferenceDao.get("Project", id)?.let { uuid ->
                intent.putUUID(PROJECT, uuid.toUUID())
            }
        }
    }

    fun hasData(bundle: Bundle?): Boolean = bundle?.getBoolean(HAS_INFO, false) == true

    fun getId(bundle: Bundle): String = bundle.getString(ID, "")

    fun setId(bundle: Bundle, id: String) = bundle.putString(ID, id)

    fun setId(intent: Intent, id: String) = intent.putExtra(ID, id)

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
        BigDecimal.valueOf(bundle.getDouble(AMOUNT, 0.0))

    fun getTags(bundle: Bundle): List<String>? = bundle.getStringArray(TAGS)?.toList()

    fun getContact(bundle: Bundle): String? = bundle.getString(CONTACT, null)
}
