package ru.alexeystarchikov.moneywallet.accounts

import android.annotation.SuppressLint
import android.view.*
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
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import java.lang.ref.WeakReference

internal class AccountAdapter(
    private val database: MoneyWalletDatabase,
    menuInflater: MenuInflater,
    private val contextMenuHandler: (() -> Unit)? = null
) : RecyclerView.Adapter<AccountHolder>(), ActionCompletionContract {
    var mAccounts: MutableList<AccountWithCurrency> = mutableListOf()
    var position = 0
    private var reorder = false
    var touchHelper: ItemTouchHelper? = null
    private val menuInflaterReference = WeakReference(menuInflater)

    override fun getItemCount(): Int {
        return mAccounts.size
    }

    override fun onBindViewHolder(holder: AccountHolder, position: Int) {
        val account = mAccounts[position].account
        val currency = mAccounts[position].currency
        currency.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(holder.itemView.context))
        doBind(holder, account, currency)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun doBind(holder: AccountHolder, account: Account, currency: Currency) {
        holder.bind(account, currency, reorder, database.accountDao)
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
                menuInflaterReference.get()!!,
                contextMenuHandler
            )
            AccountType.DebitCard -> DebitCardAccountHolder(
                layoutInflater.inflate(
                    R.layout.list_item_account_debit_card,
                    parent,
                    false
                ),
                menuInflaterReference.get()!!,
                contextMenuHandler
            )
            AccountType.CreditCard -> CreditCardAccountHolder(
                layoutInflater.inflate(
                    R.layout.list_item_account_credit_card,
                    parent,
                    false
                ),
                menuInflaterReference.get()!!,
                contextMenuHandler
            )
            else -> AccountHolder(
                layoutInflater.inflate(R.layout.list_item_account, parent, false),
                menuInflaterReference.get()!!,
                contextMenuHandler
            )
        }
        viewHolder.itemView.setOnLongClickListener {
            position = viewHolder.bindingAdapterPosition
            false
        }
        return viewHolder
    }

    override fun getItemViewType(position: Int): Int {
        return mAccounts[position].account.type.int
    }

    fun setItems(accounts: List<AccountWithCurrency>) {
        val diffResult = DiffUtil.calculateDiff(
            MyDiffCallback(
                accounts,
                mAccounts
            )
        )
        mAccounts = accounts.toMutableList()
        diffResult.dispatchUpdatesTo(this)
    }

    override fun onViewMoved(oldPosition: Int, newPosition: Int) {
        val target = mAccounts[oldPosition]
        mAccounts.removeAt(oldPosition)
        mAccounts.add(newPosition, target)
        notifyItemMoved(oldPosition, newPosition)
    }

    override fun onViewSwiped(position: Int) {}

    var reorderMode
        get() = reorder
        set(value) {
            this.reorder = value
            notifyItemRangeChanged(0, mAccounts.size)
        }

    private class MyDiffCallback(
        val oldAccounts: List<AccountWithCurrency>,
        var newAccounts: List<AccountWithCurrency>
    ) : DiffUtil.Callback() {
        override fun getOldListSize(): Int =
            oldAccounts.size

        override fun getNewListSize(): Int =
            newAccounts.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
            oldAccounts[oldItemPosition].account.id == newAccounts[newItemPosition].account.id

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
            oldAccounts[oldItemPosition].account == newAccounts[newItemPosition].account
    }
}
