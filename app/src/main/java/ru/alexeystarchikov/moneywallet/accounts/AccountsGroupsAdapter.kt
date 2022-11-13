package ru.alexeystarchikov.moneywallet.accounts

import android.content.DialogInterface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.exposed.StickyHeader
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.dao.pojo.CurrencyWithRate
import ru.alexeystarchikov.moneywallet.databinding.ListItemAccountBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemAccountsGroupHeaderBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemNoAccountsBinding
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.math.BigDecimal
import java.util.*

class AccountsGroupsAdapter internal constructor(
    private val mDatabase: MoneyWalletDatabase,
    private val eventBus: EventBus,
    private val contextMenuHandler: ((AccountWithCurrency) -> Unit)? = null
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), StickyHeaderHandler {
    private var mItems: MutableList<ListItem> = ArrayList()
    private lateinit var mainCurrency: Currency

    var position = 0

    fun getAccount(position: Int): Account? {
        val item = mItems[position]
        return if (!item.isHeader) {
            (item as AccountItem).account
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
            1 -> AccountHolder(
                ListItemAccountBinding.inflate(layoutInflater, parent, false),
                contextMenuHandler
            )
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
            (holder as GroupHolder).bind(mItems[position] as HeaderItem, mainCurrency)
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

    fun setItems(items: List<AccountGroupDetails>, currencies: List<CurrencyWithRate>) {
        val newItems = ArrayList<ListItem>()
        mainCurrency = currencies.first { it.currency.isMain }.currency
        val dao = mDatabase.accountDao
        for (group in items) {
            val item = HeaderItem(group.accountsGroup)
            newItems.add(item)
            var balance = BigDecimal.ZERO
            if (group.accounts.isEmpty())
                newItems.add(EmptyItem())
            for (account in group.accounts) {
                val currency = currencies.firstOrNull { it.currency.id == account.currencyId }
                val rate = currency?.rateValue ?: 1.0
                balance = balance.add(
                    if (account.balance != null) account.balance!!.multiply(
                        BigDecimal.valueOf(
                            rate
                        )
                    ) else dao.getBalance(account.id).multiply(BigDecimal.valueOf(rate))
                )
                newItems.add(AccountItem(account, currency?.currency ?: mainCurrency))
            }
            item.amount = balance
        }

        val diffResult = DiffUtil.calculateDiff(ItemDiffCallback(mItems, newItems))
        mItems = newItems.toMutableList()
        diffResult.dispatchUpdatesTo(this)
    }

    private class ItemDiffCallback(
        val oldItems: List<ListItem>,
        var newItems: List<ListItem>
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int =
            oldItems.size

        override fun getNewListSize(): Int =
            newItems.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
            oldItems[oldItemPosition] == newItems[newItemPosition]

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val oldItem = oldItems[oldItemPosition]
            val newItem = newItems[newItemPosition]
            if (oldItem.javaClass != newItem.javaClass)
                return false

            if (oldItem is HeaderItem && newItem is HeaderItem) {
                return oldItem.amount.compareTo(newItem.amount) == 0 &&
                        oldItem.Group.id == newItem.Group.id
            }

            if (oldItem is AccountItem && newItem is AccountItem) {
                return oldItem.account.id == newItem.account.id &&
                        oldItem.currency.id == newItem.currency.id
            }

            if (oldItem is EmptyItem && newItem is EmptyItem) {
                return true
            }

            return false
        }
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

    private class AccountItem(var account: Account, var currency: Currency) : ListItem()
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
                        eventBus.publish(
                            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
                            DataChangeNotification("AccountsGroup", mItem?.Group)
                        )
                        notifyItemRangeRemoved(position, endPosition - position)
                    }
                    .show()
            }
        }
    }

    private inner class AccountHolder(
        private val binding: ListItemAccountBinding,
        private val contextMenuHandler: ((AccountWithCurrency) -> Unit)? = null
    ) : RecyclerView.ViewHolder(binding.root) {
        private lateinit var mAccount: Account
        private lateinit var mCurrency: Currency

        fun bind(accountItem: AccountItem) {
            mAccount = accountItem.account
            mCurrency = accountItem.currency
            if (mAccount.hasImage() && mAccount.image != null) {
//                val bmp = BitmapFactory.decodeByteArray(mAccount!!.image, 0,
//                        mAccount!!.image!!.size)
                try {
                    val bmp = decodeSampledBitmapFromResource(mAccount.image!!, 100, 100)
                    binding.accountImage.setImageBitmap(bmp)
                } catch (e: Exception) {
//                    val properties = hashMapOf(
//                            "Source" to "AccountsGroupsAdapter AccountHolder account image",
//                            "Image size" to mAccount?.image?.size?.toString()
//                    )
//                    CrashesHelper.logError(e, properties, listOf(ErrorAttachmentLog.attachmentWithBinary(mAccount?.image, "image.dat", "application/octet-stream")))
                    binding.accountImage.setImageResource(mAccount.type.getImageResource())
                }
            } else {
                binding.accountImage.setImageResource(mAccount.type.getImageResource())
            }
            binding.accountClosed.visibility = if (mAccount.isOpen) View.GONE else View.VISIBLE
            binding.accountName.text = mAccount.name
            binding.accountType.setText(
                when (mAccount.type) {
                    AccountType.BankAccount -> R.string.account_type_bankaccount
                    AccountType.Cash -> R.string.account_type_cash
                    AccountType.Credit -> R.string.account_type_credit
                    AccountType.CreditCard -> R.string.account_type_creditcard
                    AccountType.DebitCard -> R.string.account_type_debitcard
                    AccountType.Investments -> R.string.account_type_investments
                    AccountType.Loan -> R.string.account_type_loan
                    AccountType.Deposit -> R.string.account_type_deposit
                    AccountType.Other -> R.string.account_type_other
                }
            )
            if (mAccount.balance == null) {
                mAccount.balance = mDatabase.accountDao.getBalance(mAccount.id)
                mDatabase.accountDao.update(mAccount)
            }
            binding.accountBalance.text = mCurrency.amountToText(mAccount.balance)
            binding.accountBalance.setTextColor(
                ContextCompat.getColor(
                    itemView.context,
                    if (mAccount.balance!! < BigDecimal.ZERO)
                        R.color.accountNegativeBalance
                    else
                        R.color.accountPositiveBalance
                )
            )
        }

        init {
            itemView.setOnClickListener {
                //updating last used account
                val preferences = PreferenceManager.getDefaultSharedPreferences(itemView.context)
                preferences.edit().putUUID(PreferencesHelper.LAST_USED_ACCOUNT_ID, mAccount.id)
                    .apply()
                //launching account details
                val intent = AccountDetailsActivity.newIntent(itemView.context, mAccount.id, mAccount.type)
                it.context.startActivity(intent)
            }
            itemView.setOnCreateContextMenuListener { _, _, _ ->
                contextMenuHandler?.invoke(
                    AccountWithCurrency().apply {
                        account = mAccount
                        currency = mCurrency
                    }
                )
            }
        }
    }

    private inner class EmptyHolder(binding: ListItemNoAccountsBinding) :
        RecyclerView.ViewHolder(binding.root)
}
