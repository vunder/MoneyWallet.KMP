package ru.alexeystarchikov.moneywallet.preferences

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.annotation.RequiresApi
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.math.BigDecimal
import java.util.*

object ShortcutsHelper {
    const val ID = "shortcut_ID"
    private const val SHORT_TITLE = "short_title"
    private const val LONG_TITLE = "long_title"
    private const val HAS_INFO = "shortcut_info"
    private const val CONFIRM = "extra_confirm"
    private const val CATEGORY = "extra_category"
    private const val PROJECT = "extra_project"
    private const val RECEIVER = "extra_receiver"
    private const val MEMO = "extra_memo"
    private const val AMOUNT = "extra_amount"
    private const val ACCOUNT = "extra_account"
    private const val TAGS = "extra_tags"
    private const val USE_UUID = "use_uuid"
    private const val CONTACT = "extra_contact"

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    fun removeQrCodeScanShortcut(context: Context) {
        val shortcutManager = context.getSystemService(ShortcutManager::class.java)
        shortcutManager.removeDynamicShortcuts(listOf("qrcode_scan"))
    }

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    fun installQrCodeScanShortcut(context: Context) {
        val shortcutManager = context.getSystemService(ShortcutManager::class.java)
        if (shortcutManager.dynamicShortcuts.find { it.id == "qrcode_scan" } != null)
            return

        val intent = Intent(Intent.ACTION_VIEW)
            .setPackage(BuildConfig.APPLICATION_ID)
            .setClass(context, MainActivity::class.java)
        intent.data = Uri.parse("SCAN_QR_CODE")
        intent.putExtra(ShortcutsHelper.ID, "qrcode_scan")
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
        setData(intent, transaction, tags)
        intent.putExtra(ID, id)
        return ShortcutInfo.Builder(context, id)
            .setShortLabel(shortText)
            .setLongLabel(longText)
            .setIcon(Icon.createWithResource(context, R.drawable.ic_add_shortcut_24dp))
            .setIntent(intent)
            .build()
    }

    fun setData(intent: Intent, transaction: Transaction, tags: List<String?>?) {
        intent
            .putExtra(HAS_INFO, true)
            .putExtra(USE_UUID, true)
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

    fun bundleToTransaction(bundle: Bundle, database: MoneyWalletDatabase): Transaction =
        Transaction().apply {
            val useUUID = useUUID(bundle)
            isConfirmed = bundle.getBoolean(CONFIRM, false)
            if (bundle.containsKey(CATEGORY)) {
                categoryId = if (useUUID) {
                    bundle.getUUID(CATEGORY)
                } else {
                    val id = bundle.getInt(CATEGORY)
                    database.idReferenceDao.get("Category", id)
                }
            }
            if (bundle.containsKey(RECEIVER)) {
                receiverId = if (useUUID) {
                    bundle.getUUID(RECEIVER)
                } else {
                    val id = bundle.getInt(RECEIVER)
                    database.idReferenceDao.get("Receiver", id)
                }
            }
            if (bundle.containsKey(PROJECT)) {
                projectId = if (useUUID) {
                    bundle.getUUID(PROJECT)
                } else {
                    val id = bundle.getInt(PROJECT)
                    database.idReferenceDao.get("Project", id)
                }
            }
            memo = bundle.getString(MEMO)
            amount = BigDecimal.valueOf(bundle.getDouble(AMOUNT))
            accountId = if (useUUID) {
                bundle.getUUID(ACCOUNT)
            } else {
                val id = bundle.getInt(ACCOUNT)
                database.idReferenceDao.get("Account", id) ?: emptyGuid()
            }
            contact = bundle.getString(CONTACT, null)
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
                intent.putUUID(ACCOUNT, uuid)
            }
        }
        if (intent.hasExtra(RECEIVER)) {
            val id = intent.getIntExtra(RECEIVER, 0)
            intent.removeExtra(RECEIVER)
            database.idReferenceDao.get("Receiver", id)?.let { uuid ->
                intent.putUUID(RECEIVER, uuid)
            }
        }
        if (intent.hasExtra(CATEGORY)) {
            val id = intent.getIntExtra(CATEGORY, 0)
            intent.removeExtra(CATEGORY)
            database.idReferenceDao.get("Category", id)?.let { uuid ->
                intent.putUUID(CATEGORY, uuid)
            }
        }
        if (intent.hasExtra(PROJECT)) {
            val id = intent.getIntExtra(PROJECT, 0)
            intent.removeExtra(PROJECT)
            database.idReferenceDao.get("Project", id)?.let { uuid ->
                intent.putUUID(PROJECT, uuid)
            }
        }
    }

    fun bundleToTags(bundle: Bundle): List<String> =
        bundle.getStringArray(TAGS)?.toList() ?: emptyList()

    private fun useUUID(bundle: Bundle): Boolean = bundle.getBoolean(USE_UUID, false)

    fun hasData(bundle: Bundle?): Boolean = bundle?.getBoolean(HAS_INFO, false) == true

    fun getId(bundle: Bundle): String = bundle.getString(ID, "")

    fun setId(bundle: Bundle, id: String) = bundle.putString(ID, id)

    fun setId(intent: Intent, id: String) = intent.putExtra(ID, id)

    fun getShortTitle(bundle: Bundle): String = bundle.getString(SHORT_TITLE, "")

    fun setShortTitle(intent: Intent, title: String) = intent.putExtra(SHORT_TITLE, title)

    fun getLongTitle(bundle: Bundle): String = bundle.getString(LONG_TITLE, "")

    fun setLongTitle(intent: Intent, title: String) = intent.putExtra(LONG_TITLE, title)

    fun getCategoryId(bundle: Bundle): UUID? =
        if (bundle.containsKey(CATEGORY)) bundle.getUUID(CATEGORY) else null

    fun getReceiverId(bundle: Bundle): UUID? =
        if (bundle.containsKey(RECEIVER)) bundle.getUUID(RECEIVER) else null

    fun getProjectId(bundle: Bundle): UUID? =
        if (bundle.containsKey(PROJECT)) bundle.getUUID(PROJECT) else null

    fun getAccountId(bundle: Bundle): UUID = bundle.getUUID(ACCOUNT)

    fun getConfirmed(bundle: Bundle): Boolean = bundle.getBoolean(CONFIRM, false)

    fun getMemo(bundle: Bundle): String? = bundle.getString(MEMO, null)

    fun getAmount(bundle: Bundle): BigDecimal =
        BigDecimal.valueOf(bundle.getDouble(AMOUNT, 0.0))

    fun getTags(bundle: Bundle): List<String>? = bundle.getStringArray(TAGS)?.toList()

    fun getContact(bundle: Bundle): String? = bundle.getString(CONTACT, null)
}
