package ru.alexeystarchikov.moneywallet.accounts

import android.annotation.SuppressLint
import android.view.*
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.holders.AccountHolder
import ru.alexeystarchikov.moneywallet.accounts.holders.CreditCardAccountHolder
import ru.alexeystarchikov.moneywallet.accounts.holders.DebitCardAccountHolder
import ru.alexeystarchikov.moneywallet.accounts.holders.LoanAccountHolder
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.TouchHelper.ActionCompletionContract
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import java.lang.ref.WeakReference
import java.util.*

internal class AccountAdapter(
    private val database: MoneyWalletDatabase,
    menuInflater: MenuInflater
) : RecyclerView.Adapter<AccountHolder>(), ActionCompletionContract {
    val mAccounts: MutableList<Account> = ArrayList()
    private val mCurrencies: Dictionary<Int, Currency?> = Hashtable()
    private var reorder = false
    private var touchHelper: ItemTouchHelper? = null
    private val menuInflaterReference = WeakReference(menuInflater)
    var position = 0

    override fun getItemCount(): Int {
        return mAccounts.size
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onBindViewHolder(holder: AccountHolder, position: Int) {
        val account = mAccounts[position]
        var currency = mCurrencies[account.currencyId]
        if (currency == null) {
            currency = database.currencyDao[account.currencyId] ?: database.currencyDao.mainCurrency
            currency?.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(holder.itemView.context))
            mCurrencies.put(account.currencyId, currency)
        }
        holder.bind(account, currency!!, reorder, database.accountDao)
        holder.mReorderImageView.setOnLongClickListener { true }
        holder.mReorderImageView.setOnTouchListener { _: View?, motionEvent: MotionEvent ->
            if (motionEvent.actionMasked == MotionEvent.ACTION_DOWN) {
                touchHelper!!.startDrag(holder)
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
                menuInflaterReference.get()!!
            )
            AccountType.DebitCard -> DebitCardAccountHolder(
                layoutInflater.inflate(
                    R.layout.list_item_account_debit_card,
                    parent,
                    false
                ),
                menuInflaterReference.get()!!
            )
            AccountType.CreditCard -> CreditCardAccountHolder(
                layoutInflater.inflate(
                    R.layout.list_item_account_credit_card,
                    parent,
                    false
                ),
                menuInflaterReference.get()!!
            )
            else -> AccountHolder(
                layoutInflater.inflate(R.layout.list_item_account, parent, false),
                menuInflaterReference.get()!!
            )
        }
        viewHolder.itemView.setOnLongClickListener {
            position = viewHolder.bindingAdapterPosition
            false
        }
        return viewHolder
    }

    override fun getItemViewType(position: Int): Int {
        return mAccounts[position].type.int
    }

    fun setItems(accounts: List<Account>?) {
//            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new MyDiffCallback(accounts, mAccounts));
//            diffResult.dispatchUpdatesTo(this);
//            mAccounts = accounts;
        mAccounts.clear()
        mAccounts.addAll(accounts!!)
        notifyDataSetChanged()
    }

    override fun onViewMoved(oldPosition: Int, newPosition: Int) {
        val target = mAccounts[oldPosition]
        mAccounts.removeAt(oldPosition)
        mAccounts.add(newPosition, target)
        notifyItemMoved(oldPosition, newPosition)
    }

    override fun onViewSwiped(position: Int) {}

    fun setTouchHelper(touchHelper: ItemTouchHelper?) {
        this.touchHelper = touchHelper
    }

    fun setReorderMode(reorder: Boolean) {
        this.reorder = reorder
        notifyDataSetChanged()
    } //        private class MyDiffCallback extends DiffUtil.Callback{
    //
    //            List<Account> oldAccounts;
    //            List<Account> newAccounts;
    //
    //            MyDiffCallback(List<Account> newItems, List<Account> oldItems) {
    //                this.newAccounts = newItems;
    //                this.oldAccounts = oldItems;
    //            }
    //
    //            @Override
    //            public int getOldListSize() {
    //                return oldAccounts != null ? oldAccounts.size() : 0;
    //            }
    //
    //            @Override
    //            public int getNewListSize() {
    //                return newAccounts != null ? newAccounts.size() : 0;
    //            }
    //
    //            @Override
    //            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
    //                return oldAccounts.get(oldItemPosition).getId() == newAccounts.get(newItemPosition).getId();
    //            }
    //
    //            @Override
    //            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
    //                return oldAccounts.get(oldItemPosition).equals(newAccounts.get(newItemPosition));
    //            }
    //
    //            @Nullable
    //            @Override
    //            public Object getChangePayload(int oldItemPosition, int newItemPosition) {
    //                //you can return particular field for changed item.
    //                return super.getChangePayload(oldItemPosition, newItemPosition);
    //            }
    //
    //        }
}
