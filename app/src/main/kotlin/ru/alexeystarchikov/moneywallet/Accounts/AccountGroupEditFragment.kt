package ru.alexeystarchikov.moneywallet.Accounts

import android.annotation.SuppressLint
import android.content.DialogInterface
import android.os.Bundle
import android.view.*
import android.view.ContextMenu.ContextMenuInfo
import android.view.View.OnCreateContextMenuListener
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.reactivex.rxjava3.disposables.CompositeDisposable
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Dialogs.AccountSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.OnBackPressed
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.StringUtils.isEmpty
import ru.alexeystarchikov.moneywallet.ViewModels.AccountGroupEditViewModel
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountGroupEditBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.rxExtensions.RxTextView
import ru.alexeystarchikov.moneywallet.rxExtensions.RxView
import java.math.BigDecimal
import java.util.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class AccountGroupEditFragment : Fragment(), OnBackPressed {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    private var mAdapter: AccountAdapter? = null
    private var mGroupId = 0
    private var mViewModel: AccountGroupEditViewModel? = null
    private val mDisposable = CompositeDisposable()
    private var _binding: FragmentAccountGroupEditBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mGroupId = arguments?.getInt(ARG_ACCOUNT_GROUP_ID, 0) ?: 0
        (activity?.application as App).appComponent.inject(this)
        activity?.setTitle(if (mGroupId > 0) R.string.account_group_edit_title else R.string.account_group_create_title)
        mViewModel = ViewModelProvider(this, mViewModelFactory).get(AccountGroupEditViewModel::class.java)
        mViewModel!!.setGroupId(mGroupId)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentAccountGroupEditBinding.inflate(inflater, container, false)
        bindView()
        setHasOptionsMenu(true)
        return binding.root
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.account_group_edit_delete) {
            val position = try {
                mAdapter!!.position
            } catch (e: Exception) {
                return super.onContextItemSelected(item)
            }
            val account = mAdapter!!.mAccounts[position]
            mViewModel!!.deleteAccount(account)
            return true
        }
        return super.onContextItemSelected(item)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        mDisposable.dispose()
    }

    override fun onBackPressed(): Boolean {
        if (mViewModel!!.hadChanged()) {
            AlertDialog.Builder(requireActivity())
                    .setTitle(R.string.account_group_edit_has_changed)
                    .setMessage(R.string.account_group_edit_cancel_changes)
                    .setPositiveButton(R.string.account_group_edit_confirm_cancel
                    ) { _: DialogInterface?, _: Int ->
                        mViewModel!!.discartChanges()
                        activity?.onBackPressed()
                    }
                    .setNegativeButton(R.string.dialog_no, null)
                    .show()
            return false
        }
        return true
    }

    private fun addAccount() {
        val ids: MutableList<Int> = ArrayList()
        val accounts = mViewModel!!.accounts().value
        if (accounts != null) {
            for ((id) in accounts) {
                ids.add(id)
            }
        }
        mDisposable.add(
                AccountSelectionDialogFragment.select(parentFragmentManager, ids)
                        .subscribe { account: Account? -> mViewModel!!.addAccount(account) }
        )
    }

    private fun saveGroup() {
        if (isEmpty(mViewModel!!.name().value)) {
            binding.accountGroupName.error = getString(R.string.account_group_edit_name_empty_error)
            return
        } else {
            binding.accountGroupName.error = null
        }
        mViewModel!!.save()
        activity?.onBackPressed()
    }

    private fun bindView() {
        RxTextView.textChanges(binding.accountGroupName)
                .debounce(Settings.SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .doOnNext { text: String? -> mViewModel!!.raiseName(text) }
                .subscribe()
        mAdapter = AccountAdapter()
        binding.accountGroupAccounts.layoutManager = LinearLayoutManager(context)
        binding.accountGroupAccounts.adapter = mAdapter
        RxView.clickEvents(binding.accountGroupAddAccount)
                .doOnNext { addAccount() }
                .subscribe()
        RxView.clickEvents(binding.accountGroupSave)
                .doOnNext { saveGroup() }
                .subscribe()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        mViewModel!!.name().observe(viewLifecycleOwner, { text: String? ->
            val name = binding.accountGroupName.text?.toString() ?: ""
            if (text != name)
                binding.accountGroupName.setText(text)
        })
        mViewModel!!.accounts().observe(viewLifecycleOwner, { list: List<Account> -> mAdapter!!.setItems(list) })
    }

    private open inner class AccountHolder(inflater: LayoutInflater, parent: ViewGroup?) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_account, parent, false)), OnCreateContextMenuListener {
        private val mImageView = itemView.findViewById<ImageView>(R.id.account_image)
        private val mNameTextView = itemView.findViewById<TextView>(R.id.account_name)
        private val mTypeTextView = itemView.findViewById<TextView>(R.id.account_type)
        private val mStatusTextView = itemView.findViewById<TextView>(R.id.account_closed)
        val mBalanceTextView = itemView.findViewById<TextView>(R.id.account_balance)!!

        //        private val mImageView: ImageView
//        private val mNameTextView: TextView
//        private val mTypeTextView: TextView
//        private val mStatusTextView: TextView
//        var mBalanceTextView: TextView
        open fun bind(account: Account, currency: Currency?) {
            if (account.hasImage() && account.image != null) {
//                val bmp = BitmapFactory.decodeByteArray(account.image, 0,
//                        account.image?.size ?: 0)
                val bmp = decodeSampledBitmapFromResource(account.image!!, 100, 100)
                mImageView.setImageBitmap(bmp)
            } else {
                when (account.type) {
                    AccountType.BankAccount -> mImageView.setImageResource(R.drawable.account_type_bankaccount)
                    AccountType.Cash -> mImageView.setImageResource(R.drawable.account_type_cash)
                    AccountType.Credit -> mImageView.setImageResource(R.drawable.account_type_bankloan)
                    AccountType.CreditCard, AccountType.DebitCard -> mImageView.setImageResource(R.drawable.account_type_card)
                    AccountType.Investments -> mImageView.setImageResource(R.drawable.account_type_investments)
                    AccountType.Loan -> mImageView.setImageResource(R.drawable.account_type_loan)
                    AccountType.Other -> mImageView.setImageResource(R.drawable.account_type_other)
                }
            }
            mStatusTextView.visibility = if (account.isOpen) View.GONE else View.VISIBLE
            mNameTextView.text = account.name
            if (account.balance == null) {
                account.balance = mDatabase.accountDao.getBalance(account.id)
            }
            when (account.type) {
                AccountType.BankAccount -> mTypeTextView.setText(R.string.account_type_bankaccount)
                AccountType.Cash -> mTypeTextView.setText(R.string.account_type_cash)
                AccountType.Credit -> mTypeTextView.setText(R.string.account_type_credit)
                AccountType.CreditCard -> mTypeTextView.setText(R.string.account_type_creditcard)
                AccountType.DebitCard -> mTypeTextView.setText(R.string.account_type_debitcard)
                AccountType.Investments -> mTypeTextView.setText(R.string.account_type_investments)
                AccountType.Loan -> mTypeTextView.setText(R.string.account_type_loan)
                AccountType.Other -> mTypeTextView.setText(R.string.account_type_other)
            }
            mBalanceTextView.text = currency!!.amountToText(account.balance)
            if (context != null) {
                if (account.balance!! < BigDecimal.ZERO) {
                    mBalanceTextView.setTextColor(ContextCompat.getColor(context!!, R.color.accountNegativeBalance))
                } else {
                    mBalanceTextView.setTextColor(ContextCompat.getColor(context!!, R.color.accountPositiveBalance))
                }
            }
        }

        override fun onCreateContextMenu(contextMenu: ContextMenu?, view: View?,
                                         contextMenuInfo: ContextMenuInfo?) {
            if (activity != null) {
                val inflater = activity!!.menuInflater
                inflater.inflate(R.menu.context_menu_group_edit_account_item, contextMenu)
            }
        }

        init {
            itemView.setOnCreateContextMenuListener(this)
        }
    }

    private inner class LoanAccountHolder(inflater: LayoutInflater, parent: ViewGroup?) : AccountHolder(inflater, parent) {
        private val mBalanceCaption: TextView = itemView.findViewById(R.id.account_balance_caption)

        override fun bind(account: Account, currency: Currency?) {
            super.bind(account, currency)

            mBalanceTextView.text = currency!!.amountToText(account.balance!!.abs())
            mBalanceTextView.visibility = View.VISIBLE
            when {
                account.balance!! > BigDecimal.ZERO -> {
                    mBalanceCaption.setText(R.string.account_loan_owes_you)
                }
                account.balance!! < BigDecimal.ZERO -> {
                    mBalanceCaption.setText(R.string.account_loan_you_owe)
                }
                else -> {
                    mBalanceCaption.setText(R.string.dialog_ok)
                    mBalanceTextView.visibility = View.GONE
                }
            }
        }

    }

    private inner class AccountAdapter : RecyclerView.Adapter<AccountHolder>() {
        var mAccounts: List<Account> = ArrayList()
        var position = 0

        private val mCurrencies: Dictionary<Int, Currency?> = Hashtable()

        override fun getItemCount(): Int {
            return mAccounts.size
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onBindViewHolder(holder: AccountHolder, position: Int) {
            val account = mAccounts[position]
            var currency = mCurrencies[account.currencyId]
            if (currency == null) {
                currency = mDatabase.currencyDao[account.currencyId]
                        ?: mDatabase.currencyDao.mainCurrency
                if (context != null) {
                    val preserveDecimals = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
                    currency?.setPreserveDecimals(preserveDecimals)
                }
                mCurrencies.put(account.currencyId, currency)
            }
            holder.bind(account, currency)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountHolder {
            val layoutInflater = LayoutInflater.from(context)
            val viewHolder: AccountHolder
            viewHolder = if (AccountType.fromInt(viewType) == AccountType.Loan) {
                LoanAccountHolder(layoutInflater, parent)
            } else {
                AccountHolder(layoutInflater, parent)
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

        fun setItems(accounts: List<Account>) {
            val diffResult = DiffUtil.calculateDiff(MyDiffCallback(accounts, mAccounts))
            mAccounts = accounts
            diffResult.dispatchUpdatesTo(this)

//            mAccounts.clear();
//            mAccounts.addAll(accounts);
//            notifyDataSetChanged();
        }

        private inner class MyDiffCallback(var newAccounts: List<Account>?, var oldAccounts: List<Account>?) : DiffUtil.Callback() {
            override fun getOldListSize(): Int {
                return if (oldAccounts != null) oldAccounts!!.size else 0
            }

            override fun getNewListSize(): Int {
                return if (newAccounts != null) newAccounts!!.size else 0
            }

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return oldAccounts!![oldItemPosition].id == newAccounts!![newItemPosition].id
            }

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return oldAccounts!![oldItemPosition] == newAccounts!![newItemPosition]
            }
        }
    }

    companion object {
        private const val ARG_ACCOUNT_GROUP_ID = "ARG_ACCOUNT_GROUP_ID"
        fun newInstance(accountGroupId: Int): AccountGroupEditFragment {
            val fragment = AccountGroupEditFragment()
            val args = Bundle()
            args.putInt(ARG_ACCOUNT_GROUP_ID, accountGroupId)
            fragment.arguments = args
            return fragment
        }
    }
}
