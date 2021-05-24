package ru.alexeystarchikov.moneywallet.dialogs

import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.map
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.reactivex.rxjava3.core.Maybe
import io.reactivex.rxjava3.core.MaybeEmitter
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogAccountSelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class AccountSelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private var mAccountSelectionDialogListener: ((Account?) -> Unit)? = null
    private var mAdapter: AccountAdapter? = null
    private var _binding: DialogAccountSelectionBinding? = null
    private val binding get() = _binding!!

    private fun setOnAccountSelectionDialogListener(listener: ((Account?) -> Unit)?) {
        mAccountSelectionDialogListener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogAccountSelectionBinding.inflate(LayoutInflater.from(context))
        setupDialog()
        return AlertDialog.Builder(context)
            .setView(binding.root)
            .create()
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        setSelectedAccount(null)
    }

    private fun setupDialog() {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        mAdapter = AccountAdapter()
        binding.recyclerView.adapter = mAdapter
        mDatabase
            .accountDao
            .all
            .map { it.toMutableList() }
            .observe(this, { list ->
                PreferencesHelper.reorderAccountList(list, context)
                val exclude = arguments?.getIntegerArrayList(ARG_EXCLUDE) ?: emptyList<Int>()
                mAdapter!!.setItems(list.filter { !exclude.contains(it.id) })
                arguments?.getInt(ARG_ACCOUNT_ID).let {
                    for (i in list.indices) {
                        if (list[i].id == it) {
                            (binding.recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(
                                i,
                                20
                            )
                            break
                        }
                    }
                }
            })
        lifecycleScope.launchWhenStarted {
            binding.searchView.queryTextChangeFlow()
                .debounce(Settings.SEARCH_DELAY)
                .distinctUntilChanged()
                .collectLatest { searchText ->
                    queryAccounts(searchText)
                }
        }
    }

    private fun queryAccounts(searchText: String) {
        if (context != null) {
            mDatabase
                    .accountDao
                    .all
                    .map { it.toMutableList() }
                    .observe(this, { list ->
                        PreferencesHelper.reorderAccountList(list, context)
                        var i = 0
                        val text = searchText.lowercase(Locale.getDefault())
                        while (i < list.size) {
                            if (!list[i].name.lowercase(Locale.getDefault()).contains(text)) {
                                list.removeAt(i)
                            } else {
                                ++i
                            }
                        }
                    }
                    val exclude: List<Int> = arguments?.getIntegerArrayList(ARG_EXCLUDE)
                        ?: emptyList()
                    mAdapter!!.setItems(list.filter { !exclude.contains(it.id) })
                })
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setSelectedAccount(account: Account?) {
        mAccountSelectionDialogListener?.let {
            if (account != null) {
                val preferences = PreferenceManager.getDefaultSharedPreferences(context)
                preferences.edit().putInt(PreferencesHelper.LAST_USED_ACCOUNT_ID, account.id)
                    .apply()
            }
            it.invoke(account)
        }
        dismiss()
    }

    private inner class AccountHolder(inflater: LayoutInflater, parent: ViewGroup?) :
        RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_simple_account, parent, false)),
        View.OnClickListener {
        //private ImageView mImageView;
        private val mNameTextView: TextView
        private val mBalanceTextView: TextView
        private var mAccount: Account? = null

        fun bind(account: Account?, currency: Currency?) {
            mAccount = account
            //            if (mAccount.hasImage()) {
//                Bitmap bmp = BitmapFactory.decodeByteArray(mAccount.getImage(), 0,
//                        mAccount.getImage().length);
//            Bitmap bmp = ImageUtilsKt.decodeSampledBitmapFromResource(mAccount.getImage(), 100, 100);
//                mImageView.setImageBitmap(bmp);
//            } else {
//                switch (mAccount.getType()) {
//                    case BankAccount:
//                        mImageView.setImageResource(R.drawable.account_type_bankaccount);
//                        break;
//                    case Cash:
//                        mImageView.setImageResource(R.drawable.account_type_cash);
//                        break;
//                    case Credit:
//                        mImageView.setImageResource(R.drawable.account_type_bankloan);
//                        break;
//                    case CreditCard:
//                        mImageView.setImageResource(R.drawable.account_type_card);
//                        break;
//                    case DebitCard:
//                        mImageView.setImageResource(R.drawable.account_type_card);
//                        break;
//                    case Investments:
//                        mImageView.setImageResource(R.drawable.account_type_investments);
//                        break;
//                    case Loan:
//                        mImageView.setImageResource(R.drawable.account_type_loan);
//                        break;
//                    case Other:
//                        mImageView.setImageResource(R.drawable.account_type_other);
//                    default:
//                        mImageView.setImageResource(android.R.color.transparent);
//                        break;
//                }
//            }
            mNameTextView.text = mAccount!!.name
            if (mAccount!!.balance == null) {
                mAccount!!.balance = mDatabase
                    .accountDao
                    .getBalance(mAccount!!.id)
            }
            mBalanceTextView.text = currency!!.amountToText(mAccount!!.balance)
            mBalanceTextView.setTextColor(
                ContextCompat.getColor(
                    context!!,
                    if (mAccount!!.balance!! < BigDecimal.ZERO)
                        R.color.accountNegativeBalance
                    else
                        R.color.accountPositiveBalance
                )
            )
        }

        override fun onClick(view: View) {
            setSelectedAccount(mAccount!!)
        }

        init {
            itemView.setOnClickListener(this)
            //mImageView = itemView.findViewById(R.id.account_image);
            mNameTextView = itemView.findViewById(R.id.account_simple_name)
            mBalanceTextView = itemView.findViewById(R.id.account_simple_balance)
        }
    }

    private inner class AccountAdapter : RecyclerView.Adapter<AccountHolder>() {
        private val mAccounts: MutableList<Account> = ArrayList()
        private val mCurrencies: Dictionary<Int, Currency?> = Hashtable()

        override fun getItemCount(): Int {
            return mAccounts.size
        }

        override fun onBindViewHolder(holder: AccountHolder, position: Int) {
            val account = mAccounts[position]
            var currency = mCurrencies[account.currencyId]
            if (currency == null) {
                currency = mDatabase.currencyDao[account.currencyId]
                currency?.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(holder.itemView.context))
                mCurrencies.put(account.currencyId, currency)
            }
            holder.bind(account, currency)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountHolder {
            val layoutInflater = LayoutInflater.from(context)
            return AccountHolder(layoutInflater, parent)
        }

        fun setItems(accounts: List<Account>?) {
            mAccounts.clear()
            mAccounts.addAll(accounts!!)
            notifyDataSetChanged()
        }
    }

    companion object {
        private val ARG_ACCOUNT_ID = AccountSelectionDialogFragment::class.java.name + ".ACCOUNT_ID"
        private val ARG_EXCLUDE = AccountSelectionDialogFragment::class.java.name + ".EXCLUDE"

        fun select(fragmentManager: FragmentManager, selected: Account?): Maybe<Account> {
            return select(fragmentManager, selected?.id ?: 0, null)
        }

        fun select(fragmentManager: FragmentManager, selectedId: Int): Maybe<Account> {
            return select(fragmentManager, selectedId, null)
        }

        fun select(fragmentManager: FragmentManager, exclude: List<Int?>?): Maybe<Account> {
            return select(fragmentManager, 0, exclude)
        }

        fun select(
            fragmentManager: FragmentManager,
            accountId: Int,
            exclude: List<Int?>?
        ): Maybe<Account> {
            return Maybe.create { s: MaybeEmitter<Account> ->
                val fragment = AccountSelectionDialogFragment()
                val args = Bundle()
                if (accountId > 0) {
                    args.putInt(ARG_ACCOUNT_ID, accountId)
                }
                if (exclude != null && exclude.isNotEmpty()) {
                    args.putIntegerArrayList(ARG_EXCLUDE, ArrayList(exclude))
                }
                fragment.arguments = args
                fragment.show(fragmentManager, "AccountSelectionDialog")
                fragment.setOnAccountSelectionDialogListener { account ->
                    if (account != null) {
                        s.onSuccess(account)
                    }
                    s.onComplete()
                }
            }
        }
    }
}
