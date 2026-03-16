package ru.alexeystarchikov.moneywallet.helpers

import android.content.Intent
import android.os.Bundle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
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
        if (bundle.containsKey(CATEGORY)) bundle.getUuid(CATEGORY) else null

    fun getReceiverId(bundle: Bundle): Uuid? =
        if (bundle.containsKey(RECEIVER)) bundle.getUuid(RECEIVER) else null

    fun getProjectId(bundle: Bundle): Uuid? =
        if (bundle.containsKey(PROJECT)) bundle.getUuid(PROJECT) else null

    fun getAccountId(bundle: Bundle): Uuid = bundle.getUuid(ACCOUNT)

    fun getConfirmed(bundle: Bundle): Boolean = bundle.getBoolean(CONFIRM, false)

    fun getMemo(bundle: Bundle): String? = bundle.getString(MEMO, null)

    fun getAmount(bundle: Bundle): BigDecimal =
        BigDecimal.fromDouble(bundle.getDouble(AMOUNT, 0.0))

    fun getTags(bundle: Bundle): List<String>? = bundle.getStringArray(TAGS)?.toList()

    fun getContact(bundle: Bundle): String? = bundle.getString(CONTACT, null)
}

private fun Bundle.getUuid(key: String): Uuid {
    val value = this.getString(key)
    return if (value.isNullOrBlank())
        emptyGuid()
    else
        UUIDTypeConverter.toUUID(value)!!
}
