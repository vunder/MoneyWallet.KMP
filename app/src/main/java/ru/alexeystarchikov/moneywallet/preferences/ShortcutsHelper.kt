package ru.alexeystarchikov.moneywallet.preferences

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.annotation.RequiresApi
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.helpers.getUUID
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

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    fun transactionToShortcut(context: Context, id: String, shortText: String, longText: String, transaction: Transaction, tags: List<String?>?): ShortcutInfo {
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
                .putExtra(CONFIRM, transaction.isConfirmed)
        if (transaction.categoryId != null) intent.putExtra(CATEGORY, transaction.categoryId)
        if (transaction.receiverId != null) intent.putExtra(RECEIVER, transaction.receiverId)
        if (transaction.projectId != null) intent.putExtra(PROJECT, transaction.projectId)
        intent
                .putExtra(MEMO, transaction.memo)
                .putExtra(AMOUNT, transaction.amount.toDouble())
                .putExtra(ACCOUNT, transaction.accountId)
                .putExtra(TAGS, tags?.toTypedArray())
    }

    fun bundleToTransaction(bundle: Bundle): Transaction {
        val transaction = Transaction()
        transaction.isConfirmed = bundle.getBoolean(CONFIRM, false)
        if (bundle.containsKey(CATEGORY)) {
            transaction.categoryId = bundle.getUUID(CATEGORY)
        }
        if (bundle.containsKey(RECEIVER)) {
            transaction.receiverId = bundle.getUUID(RECEIVER)
        }
        if (bundle.containsKey(PROJECT)) {
            transaction.projectId = bundle.getUUID(PROJECT)
        }
        transaction.memo = bundle.getString(MEMO)
        transaction.amount = BigDecimal.valueOf(bundle.getDouble(AMOUNT))
        transaction.accountId = bundle.getUUID(ACCOUNT)
        return transaction
    }

    fun bundleToTags(bundle: Bundle): List<String> =
            bundle.getStringArray(TAGS)?.toList() ?: emptyList()

    fun hasData(bundle: Bundle?): Boolean {
        return bundle != null && bundle.getBoolean(HAS_INFO)
    }

    fun getId(bundle: Bundle): String {
        return bundle.getString(ID, "")
    }

    fun setId(bundle: Bundle, id: String) {
        bundle.putString(ID, id)
    }

    fun setId(intent: Intent, id: String) {
        intent.putExtra(ID, id)
    }

    fun getShortTitle(bundle: Bundle): String {
        return bundle.getString(SHORT_TITLE, "")
    }

    fun setShortTitle(intent: Intent, title: String) {
        intent.putExtra(SHORT_TITLE, title)
    }

    fun getLongTitle(bundle: Bundle): String {
        return bundle.getString(LONG_TITLE, "")
    }

    fun setLongTitle(intent: Intent, title: String) {
        intent.putExtra(LONG_TITLE, title)
    }

    fun getCategoryId(bundle: Bundle): UUID? {
        return if (bundle.containsKey(CATEGORY)) bundle.getUUID(CATEGORY) else null
    }

    fun getReceiverId(bundle: Bundle): UUID? {
        return if (bundle.containsKey(RECEIVER)) bundle.getUUID(RECEIVER) else null
    }

    fun getProjectId(bundle: Bundle): UUID? {
        return if (bundle.containsKey(PROJECT)) bundle.getUUID(PROJECT) else null
    }

    fun getAccountId(bundle: Bundle): UUID {
        return bundle.getUUID(ACCOUNT)
    }

    fun getConfirmed(bundle: Bundle): Boolean {
        return bundle.getBoolean(CONFIRM, false)
    }

    fun getMemo(bundle: Bundle): String? {
        return bundle.getString(MEMO, null)
    }

    fun getAmount(bundle: Bundle): BigDecimal {
        return BigDecimal.valueOf(bundle.getDouble(AMOUNT, 0.0))
    }

    fun getTags(bundle: Bundle): List<String>? =
            bundle.getStringArray(TAGS)?.toList()
}
