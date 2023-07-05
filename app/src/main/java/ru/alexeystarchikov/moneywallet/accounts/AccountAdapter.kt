package ru.alexeystarchikov.moneywallet.accounts

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.holders.AccountHolder
import ru.alexeystarchikov.moneywallet.accounts.holders.CreditCardAccountHolder
import ru.alexeystarchikov.moneywallet.accounts.holders.DebitCardAccountHolder
import ru.alexeystarchikov.moneywallet.accounts.holders.LoanAccountHolder
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.TouchHelper.ActionCompletionContract
import ru.alexeystarchikov.moneywallet.models.AccountType

internal class AccountAdapter(
    private val database: MoneyWalletDatabase,
    private val clickHandler: (View, AccountWithCurrency) -> Unit,
    private val contextMenuHandler: ((AccountWithCurrency) -> Unit)
) : RecyclerView.Adapter<AccountHolder>(), ActionCompletionContract {
    var mAccounts = mutableListOf<AccountWithCurrency>()
    var position = 0
    private var reorder = false
    var touchHelper: ItemTouchHelper? = null

    override fun getItemCount(): Int = mAccounts.size

    override fun onBindViewHolder(holder: AccountHolder, position: Int) {
        val account = mAccounts[position]
        account.currency.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(holder.itemView.context))
        doBind(holder, account)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun doBind(holder: AccountHolder, account: AccountWithCurrency) {
        holder.bind(account, reorder, database.accountDao)
        holder.mReorderImageView.setOnLongClickListener { true }
        holder.mReorderImageView.setOnTouchListener { _: View?, motionEvent: MotionEvent ->
            if (motionEvent.actionMasked == MotionEvent.ACTION_DOWN) {
                touchHelper?.startDrag(holder)
            }
            false
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountHolder {
        val layoutInflater = LayoutInflater.from(parent.context)
        val viewHolder = when (AccountType.fromInt(viewType)) {
            AccountType.Loan -> LoanAccountHolder(
                layoutInflater.inflate(
                    R.layout.list_item_account,
                    parent,
                    false
                ),
                clickHandler,
                contextMenuHandler
            )
            AccountType.DebitCard -> DebitCardAccountHolder(
                layoutInflater.inflate(
                    R.layout.list_item_account_debit_card,
                    parent,
                    false
                ),
                clickHandler,
                contextMenuHandler
            )
            AccountType.CreditCard -> CreditCardAccountHolder(
                layoutInflater.inflate(
                    R.layout.list_item_account_credit_card,
                    parent,
                    false
                ),
                clickHandler,
                contextMenuHandler
            )
            else -> AccountHolder(
                layoutInflater.inflate(R.layout.list_item_account, parent, false),
                clickHandler,
                contextMenuHandler
            )
        }
        viewHolder.itemView.setOnLongClickListener {
            position = viewHolder.bindingAdapterPosition
            false
        }
        return viewHolder
    }

    override fun getItemViewType(position: Int): Int =
        mAccounts[position].account.type.int

    fun setItems(accounts: List<AccountWithCurrency>) {
        val diffResult =
            DiffUtil.calculateDiff(AccountWithCurrencyDiffCallback(mAccounts, accounts))
        mAccounts.clear()
        mAccounts.addAll(accounts.map {
            AccountWithCurrency().apply {
                account = it.account.copy()
                currency = it.currency
            }
        })
        diffResult.dispatchUpdatesTo(this)
    }

    override fun onViewMoved(oldPosition: Int, newPosition: Int) {
        val target = mAccounts[oldPosition]
        mAccounts.removeAt(oldPosition)
        mAccounts.add(newPosition, target)
        notifyItemMoved(oldPosition, newPosition)
    }

    override fun onViewSwiped(position: Int) {}

    override fun getItemId(position: Int): Long =
        mAccounts[position].account.id.mostSignificantBits xor
                mAccounts[position].account.id.leastSignificantBits xor
                mAccounts[position].currency.id.leastSignificantBits xor
                mAccounts[position].currency.id.leastSignificantBits

    var reorderMode
        get() = reorder
        set(value) {
            this.reorder = value
            notifyItemRangeChanged(0, mAccounts.size)
        }

    private class AccountWithCurrencyDiffCallback(
        val oldItems: List<AccountWithCurrency>,
        var newItems: List<AccountWithCurrency>
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int =
            oldItems.size

        override fun getNewListSize(): Int =
            newItems.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
            oldItems[oldItemPosition].account.id == newItems[newItemPosition].account.id

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val oldItem = oldItems[oldItemPosition].account
            val newItem = newItems[newItemPosition].account
            return oldItem.name == newItem.name
                    && oldItem.description == newItem.description
                    && oldItem.balance == newItem.balance
                    && oldItem.isOpen == newItem.isOpen
                    && oldItem.additionalInfo == newItem.additionalInfo
                    && oldItem.currencyId == newItem.currencyId
                    && ((oldItem.image == null && newItem.image == null) || oldItem.image.contentEquals(
                newItem.image
            ))
        }
    }
}
