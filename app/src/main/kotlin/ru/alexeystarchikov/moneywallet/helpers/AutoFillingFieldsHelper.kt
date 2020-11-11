package ru.alexeystarchikov.moneywallet.helpers

import android.text.TextUtils
import ru.alexeystarchikov.moneywallet.StringUtils.isEmpty
import java.util.*

class AutoFillingFieldsHelper {
    private var allFields = false
    private var account = false
    private var amount = false
    private var category = false
    private var project = false
    private var contact = false
    private var memo = false
    private var splits = false

    constructor()
    constructor(value: String?) {
        state = value ?: ""
    }

    var state: String
        get() {
            val checked: MutableSet<String?> = HashSet()
            if (allFields) checked.add(ALL_FIELDS)
            if (account) checked.add(ACCOUNT_FIELD)
            if (amount) checked.add(AMOUNT_FIELD)
            if (category) checked.add(CATEGORY_FIELD)
            if (project) checked.add(PROJECT_FIELD)
            if (contact) checked.add(CONTACT_FIELD)
            if (memo) checked.add(MEMO_FIELD)
            if (splits) checked.add(SPLITS_FIELD)
            return TextUtils.join(",", checked)
        }
        private set(value) {
            val checked: Set<String> = if (isEmpty(value)) HashSet() else HashSet(Arrays.asList(*value.split(",".toRegex()).toTypedArray()))
            allFields = checked.isEmpty() || checked.contains(ALL_FIELDS)
            account = checked.isEmpty() || checked.contains(ACCOUNT_FIELD)
            amount = checked.isEmpty() || checked.contains(AMOUNT_FIELD)
            category = checked.isEmpty() || checked.contains(CATEGORY_FIELD)
            project = checked.isEmpty() || checked.contains(PROJECT_FIELD)
            contact = checked.isEmpty() || checked.contains(CONTACT_FIELD)
            memo = checked.isEmpty() || checked.contains(MEMO_FIELD)
            splits = checked.isEmpty() || checked.contains(SPLITS_FIELD)
        }

    fun allFields(): Boolean {
        return allFields
    }

    fun setAllFields(value: Boolean) {
        allFields = value
    }

    fun account(): Boolean {
        return account
    }

    fun setAccount(value: Boolean) {
        account = value
    }

    fun amount(): Boolean {
        return amount
    }

    fun setAmount(value: Boolean) {
        amount = value
    }

    fun category(): Boolean {
        return category
    }

    fun setCategory(value: Boolean) {
        category = value
    }

    fun project(): Boolean {
        return project
    }

    fun setProject(value: Boolean) {
        project = value
    }

    fun contact(): Boolean {
        return contact
    }

    fun setContact(value: Boolean) {
        contact = value
    }

    fun memo(): Boolean {
        return memo
    }

    fun setMemo(value: Boolean) {
        memo = value
    }

    fun splits(): Boolean {
        return splits
    }

    fun setSplits(value: Boolean) {
        splits = value
    }

    companion object {
        private const val ALL_FIELDS = "AllFields"
        private const val ACCOUNT_FIELD = "Account"
        private const val AMOUNT_FIELD = "Amount"
        private const val CATEGORY_FIELD = "Category"
        private const val PROJECT_FIELD = "Project"
        private const val CONTACT_FIELD = "Constact"
        private const val MEMO_FIELD = "Memo"
        private const val SPLITS_FIELD = "Splits"
    }
}
