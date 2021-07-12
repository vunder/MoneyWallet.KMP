package ru.alexeystarchikov.moneywallet.accounts

import android.app.Activity
import android.content.DialogInterface
import android.view.ContextMenu
import android.view.ContextMenu.ContextMenuInfo
import android.view.LayoutInflater
import android.view.View
import android.view.View.OnCreateContextMenuListener
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.exposed.StickyHeader
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.ListItemAccountBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemAccountsGroupHeaderBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemNoAccountsBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.util.*

class AccountsGroupsAdapter internal constructor(
    private val mDatabase: MoneyWalletDatabase,
    groups: List<AccountsGroup>?,
    preserveDecimals: Boolean
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), StickyHeaderHandler {
    private val mItems: MutableList<ListItem> = ArrayList()
    private val mCurrencies: Dictionary<Int, Currency?> = Hashtable()
    private var mMainCurrency: Currency? = null

    var position = 0

    fun getAccount(position: Int): Account? {
        val item = mItems[position]
        return if (!item.isHeader) {
            (item as AccountItem).Account
        } else null
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val layoutInflater = LayoutInflater.from(parent.context)
        val viewHolder: RecyclerView.ViewHolder = when (viewType) {
            0 -> GroupHolder(
                ListItemAccountsGroupHeaderBinding.inflate(
                    layoutInflater,
                    parent,
                    false
                )
            )
            1 -> AccountHolder(ListItemAccountBinding.inflate(layoutInflater, parent, false))
            2 -> EmptyHolder(ListItemNoAccountsBinding.inflate(layoutInflater, parent, false))
            else -> throw Exception("Unknown account group view holder type: $viewType")
        }

        (viewHolder as? EmptyHolder)?.itemView?.setOnLongClickListener {
            position = viewHolder.bindingAdapterPosition
            false
        }

        return viewHolder
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (mItems[position] is EmptyItem)
            return

        if (mItems[position].isHeader)
            (holder as GroupHolder).bind(mItems[position] as HeaderItem, mMainCurrency)
        else
            (holder as AccountHolder).bind(mItems[position] as AccountItem)
    }

    override fun getItemViewType(position: Int): Int {
        val item = mItems[position]
        if (item is EmptyItem)
            return 2
        return if (item.isHeader) 0 else 1
    }

    override fun getItemCount(): Int =
        mItems.size

    override fun getAdapterData(): List<*> =
        mItems

    fun setItems(items: List<AccountsGroup>, preserveDecimals: Boolean) {
        mMainCurrency = mDatabase.currencyDao.mainCurrency
        if (mMainCurrency != null) {
            mMainCurrency!!.setPreserveDecimals(preserveDecimals)
            mCurrencies.put(mMainCurrency!!.id, mMainCurrency)
        }
        mItems.clear()
        val dao = mDatabase.accountDao
        for (group in items) {
            val item = HeaderItem(group)
            mItems.add(item)
            var balance = BigDecimal.ZERO
            val accounts = dao.getGroupAccounts(group.id)
            if (accounts.isEmpty())
                mItems.add(EmptyItem())
            for (account in accounts) {
                var currency = mCurrencies[account.currencyId]
                if (currency == null) {
                    currency = mDatabase.currencyDao[account.currencyId]
                    currency!!.setPreserveDecimals(preserveDecimals)
                    mCurrencies.put(currency.id, currency)
                }
                val currencyRate = mDatabase.currencyRateDao[currency.id]
                val rate =
                    if (currency.isMain || currencyRate == null || currencyRate.rate == null) 1.0 else currencyRate.rate!!
                balance = balance.add(
                    if (account.balance != null) account.balance!!.multiply(
                        BigDecimal.valueOf(
                            rate
                        )
                    ) else dao.getBalance(account.id).multiply(BigDecimal.valueOf(rate))
                )
                mItems.add(AccountItem(account, currency))
            }
            item.amount = balance
        }
        notifyDataSetChanged()
    }

    private open class ListItem {
        var isHeader = false
    }

    private class HeaderItem(val Group: AccountsGroup) : ListItem(), StickyHeader {
        var amount: BigDecimal = BigDecimal.ZERO

        init {
            isHeader = true
        }
    }

    private class AccountItem(var Account: Account, var Currency: Currency?) : ListItem()
    private class EmptyItem : ListItem()

    private inner class GroupHolder(private val binding: ListItemAccountsGroupHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {
        private var mItem: HeaderItem? = null

        fun bind(item: HeaderItem?, currency: Currency?) {
            mItem = item
            binding.accountsGroupTitle.text = mItem!!.Group.name
            binding.accountsGroupAmount.text = currency?.amountToText(mItem!!.amount)
                ?: mItem!!.amount.toString()
        }

        init {
            itemView.findViewById<View>(R.id.accounts_group_edit).setOnClickListener { v: View ->
                val accountGroupEditIntent =
                    AccountGroupEditActivity.newIntent(v.context, mItem!!.Group.id)
                v.context.startActivity(accountGroupEditIntent)
            }
            itemView.findViewById<View>(R.id.accounts_group_delete).setOnClickListener { v: View ->
                AlertDialog.Builder(v.context)
                    .setTitle(R.string.account_group_delete_title)
                    .setMessage(
                        v.context.getString(
                            R.string.account_group_delete_message,
                            mItem!!.Group.name
                        )
                    )
                    .setCancelable(true)
                    .setNegativeButton(R.string.dialog_cancel, null)
                    .setPositiveButton(R.string.account_group_delete_button_yes) { _: DialogInterface?, _: Int ->
                        mDatabase.accountDao.remove(mItem!!.Group)
                        val position = bindingAdapterPosition
                        var endPosition = position + 1
                        while (endPosition < mItems.size && !mItems[endPosition].isHeader) {
                            ++endPosition
                        }
                        notifyItemRangeRemoved(position, endPosition - position)
                    }
                    .show()
            }
        }
    }

    private inner class AccountHolder(private val binding: ListItemAccountBinding) :
        RecyclerView.ViewHolder(binding.root), View.OnClickListener, OnCreateContextMenuListener {
        private var mAccount: Account? = null

        fun bind(accountItem: AccountItem) {
            mAccount = accountItem.Account
            val currency = accountItem.Currency
            if (mAccount!!.hasImage() && mAccount!!.image != null) {
//                val bmp = BitmapFactory.decodeByteArray(mAccount!!.image, 0,
//                        mAccount!!.image!!.size)
                try {
                    val bmp = decodeSampledBitmapFromResource(mAccount!!.image!!, 100, 100)
                    binding.accountImage.setImageBitmap(bmp)
                } catch (e: Exception) {
//                    val properties = hashMapOf(
//                            "Source" to "AccountsGroupsAdapter AccountHolder account image",
//                            "Image size" to mAccount?.image?.size?.toString()
//                    )
//                    CrashesHelper.logError(e, properties, listOf(ErrorAttachmentLog.attachmentWithBinary(mAccount?.image, "image.dat", "application/octet-stream")))
                    binding.accountImage.setImageResource(mAccount!!.type.getImageResource())
                }
            } else {
                binding.accountImage.setImageResource(mAccount!!.type.getImageResource())
            }
            binding.accountClosed.visibility = if (mAccount!!.isOpen) View.GONE else View.VISIBLE
            binding.accountName.text = mAccount!!.name
            binding.accountType.setText(
                when (mAccount!!.type) {
                    AccountType.BankAccount -> R.string.account_type_bankaccount
                    AccountType.Cash -> R.string.account_type_cash
                    AccountType.Credit -> R.string.account_type_credit
                    AccountType.CreditCard -> R.string.account_type_creditcard
                    AccountType.DebitCard -> R.string.account_type_debitcard
                    AccountType.Investments -> R.string.account_type_investments
                    AccountType.Loan -> R.string.account_type_loan
                    AccountType.Other -> R.string.account_type_other
                }
            )
            if (mAccount!!.balance == null) {
                mAccount!!.balance = mDatabase.accountDao.getBalance(mAccount!!.id)
                mDatabase.accountDao.update(mAccount!!)
            }
            binding.accountBalance.text = currency!!.amountToText(mAccount!!.balance)
            binding.accountBalance.setTextColor(
                ContextCompat.getColor(
                    itemView.context,
                    if (mAccount!!.balance!! < BigDecimal.ZERO)
                        R.color.accountNegativeBalance
                    else
                        R.color.accountPositiveBalance
                )
            )
        }

        override fun onClick(view: View) {
            //updating last used account
            val preferences = PreferenceManager.getDefaultSharedPreferences(itemView.context)
            preferences.edit().putInt(PreferencesHelper.LAST_USED_ACCOUNT_ID, mAccount!!.id).apply()
            //launching account details
            val intent = AccountDetailsActivity.newIntent(itemView.context, mAccount!!.id)
            itemView.context.startActivity(intent)
        }

        override fun onCreateContextMenu(menu: ContextMenu?, v: View?, menuInfo: ContextMenuInfo?) {
            (itemView.context as? Activity)?.menuInflater?.inflate(
                R.menu.context_menu_account_item,
                menu
            )
        }

        init {
            itemView.setOnClickListener(this)
            itemView.setOnCreateContextMenuListener(this)
        }
    }

    private inner class EmptyHolder(binding: ListItemNoAccountsBinding) :
        RecyclerView.ViewHolder(binding.root)

    init {
        groups?.let { setItems(it, preserveDecimals) }
    }
}
