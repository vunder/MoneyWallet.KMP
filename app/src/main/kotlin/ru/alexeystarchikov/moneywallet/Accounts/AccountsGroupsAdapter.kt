package ru.alexeystarchikov.moneywallet.Accounts

import android.app.Activity
import android.content.DialogInterface
import android.graphics.BitmapFactory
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
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.ListItemAccountBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemAccountsGroupHeaderBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.util.*

class AccountsGroupsAdapter internal constructor(private val mDatabase: MoneyWalletDatabase, groups: List<AccountsGroup>?, preserveDecimals: Boolean) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), StickyHeaderHandler {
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
        val viewHolder: RecyclerView.ViewHolder = if (viewType == 0) GroupHolder(ListItemAccountsGroupHeaderBinding.inflate(layoutInflater, parent, false)) else AccountHolder(ListItemAccountBinding.inflate(layoutInflater, parent, false))
        viewHolder.itemView.setOnLongClickListener {
            position = viewHolder.bindingAdapterPosition
            false
        }
        return viewHolder
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (mItems[position].isHeader) {
            (holder as GroupHolder).bind(mItems[position] as HeaderItem, mMainCurrency)
        } else {
            (holder as AccountHolder).bind(mItems[position] as AccountItem)
        }
    }

    override fun getItemViewType(position: Int): Int {
        val item = mItems[position]
        return if (item.isHeader) 0 else 1
    }

    override fun getItemCount(): Int {
        return mItems.size
    }

    override fun getAdapterData(): List<*> {
        return mItems
    }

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
            for (account in dao.getGroupAccounts(group.id)) {
                var currency = mCurrencies[account.currencyId]
                if (currency == null) {
                    currency = mDatabase.currencyDao[account.currencyId]
                    currency!!.setPreserveDecimals(preserveDecimals)
                    mCurrencies.put(currency.id, currency)
                }
                val currencyRate = mDatabase.currencyDao.getRate(currency.id)
                val rate = if (currency.isMain || currencyRate == null || currencyRate.rate == null) 1.0 else currencyRate.rate!!
                balance = balance.add(if (account.balance != null) account.balance!!.multiply(BigDecimal.valueOf(rate)) else dao.getBalance(account.id).multiply(BigDecimal.valueOf(rate))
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

    private inner class GroupHolder(private val binding: ListItemAccountsGroupHeaderBinding) : RecyclerView.ViewHolder(binding.root) {
        private var mItem: HeaderItem? = null

        fun bind(item: HeaderItem?, currency: Currency?) {
            mItem = item
            binding.accountsGroupTitle.text = mItem!!.Group.name
            binding.accountsGroupAmount.text = currency?.amountToText(mItem!!.amount)
                ?: mItem!!.amount.toString()
        }

        init {
            itemView.findViewById<View>(R.id.accounts_group_edit).setOnClickListener { v: View ->
                val accountGroupEditIntent = AccountGroupEditActivity.newIntent(v.context, mItem!!.Group.id)
                v.context.startActivity(accountGroupEditIntent)
            }
            itemView.findViewById<View>(R.id.accounts_group_delete).setOnClickListener { v: View ->
                AlertDialog.Builder(v.context)
                    .setTitle(R.string.account_group_delete_title)
                    .setMessage(v.context.getString(R.string.account_group_delete_message, mItem!!.Group.name))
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

    private inner class AccountHolder(private val binding: ListItemAccountBinding) : RecyclerView.ViewHolder(binding.root), View.OnClickListener, OnCreateContextMenuListener {
        private var mAccount: Account? = null

        fun bind(accountItem: AccountItem) {
            mAccount = accountItem.Account
            val currency = accountItem.Currency
            if (mAccount!!.hasImage() && mAccount!!.image != null) {
//                val bmp = BitmapFactory.decodeByteArray(mAccount!!.image, 0,
//                        mAccount!!.image!!.size)
                val bmp = decodeSampledBitmapFromResource(mAccount!!.image!!, 100, 100)
                binding.accountImage.setImageBitmap(bmp)
            } else {
                when (mAccount!!.type) {
                    AccountType.BankAccount -> binding.accountImage.setImageResource(R.drawable.account_type_bankaccount)
                    AccountType.Cash -> binding.accountImage.setImageResource(R.drawable.account_type_cash)
                    AccountType.Credit -> binding.accountImage.setImageResource(R.drawable.account_type_bankloan)
                    AccountType.CreditCard,
                    AccountType.DebitCard -> binding.accountImage.setImageResource(R.drawable.account_type_card)
                    AccountType.Investments -> binding.accountImage.setImageResource(R.drawable.account_type_investments)
                    AccountType.Loan -> binding.accountImage.setImageResource(R.drawable.account_type_loan)
                    AccountType.Other -> binding.accountImage.setImageResource(R.drawable.account_type_other)
                }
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
                mDatabase.accountDao.update(mAccount)
            }
            binding.accountBalance.text = currency!!.amountToText(mAccount!!.balance)
            binding.accountBalance.setTextColor(ContextCompat.getColor(
                    itemView.context,
                    if (mAccount!!.balance!! < BigDecimal.ZERO)
                        R.color.accountNegativeBalance
                    else
                        R.color.accountPositiveBalance
            ))
        }

        override fun onClick(view: View) {
            //updating last used account
            val preferences = PreferenceManager.getDefaultSharedPreferences(itemView.context)
            preferences.edit().putInt(PreferencesHelper.LAST_USED_ACCOUNT_ID, mAccount!!.id).apply()
            //launching account details
            val intent = AccountDetailsActivity.newIntent(itemView.context, mAccount!!.id)
            itemView.context.startActivity(intent)
        }

        override fun onCreateContextMenu(contextMenu: ContextMenu, view: View,
                                         contextMenuInfo: ContextMenuInfo) {
            (itemView.context as? Activity)?.menuInflater?.inflate(R.menu.context_menu_account_item, contextMenu)
        }

        init {
            itemView.setOnClickListener(this)
            itemView.setOnCreateContextMenuListener(this)
        }
    }

    init {
        groups?.let { setItems(it, preserveDecimals) }
    }
}
