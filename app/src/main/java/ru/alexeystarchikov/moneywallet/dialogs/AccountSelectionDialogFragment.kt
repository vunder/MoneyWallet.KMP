package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.DialogAccountSelectionBinding
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.math.BigDecimal
import java.util.Dictionary
import java.util.Hashtable
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class AccountSelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var preferenceAccessor: ApplicationPreferenceAccessor

    private var mAccountSelectionDialogListener: ((Account?) -> Unit)? = null
    private var mAdapter: AccountAdapter? = null
    private var _binding: DialogAccountSelectionBinding? = null
    private var setAccountAsDefault = true
    private val binding get() = _binding!!

    private fun setOnAccountSelectionDialogListener(listener: ((Account?) -> Unit)?) {
        mAccountSelectionDialogListener = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogAccountSelectionBinding.inflate(layoutInflater)
        setupDialog()
        return AlertDialog.Builder(requireContext())
            .setView(binding.root)
            .create()
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        setSelectedAccount(null)
    }

    private fun setupDialog() {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        mAdapter = AccountAdapter { account -> setSelectedAccount(account) }
        binding.recyclerView.adapter = mAdapter

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.searchView.queryTextChangeFlow()
                    .map<String, String?> { it }
                    .onStart { emit(null) }
                    .debounce(Settings.SEARCH_DELAY)
                    .distinctUntilChanged()
                    .flatMapMerge {
                        mDatabase.accountRepo.allWithBalance
                            .map { a ->
                                Pair(a.toMutableList(), it)
                            }
                    }
                    .collectLatest { list ->
                        setAccounts(list.first, list.second ?: "", list.second == null)
                    }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setAccounts(
        list: MutableList<Account>,
        searchText: String = "",
        scrollList: Boolean = true
    ) {
        PreferencesHelper.reorderAccountList(list, requireContext())

        if (searchText.isNotBlank()) {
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

        val exclude: List<UUID> =
            arguments?.getStringArray(ARG_EXCLUDE)?.map { it.toUUID() }
                ?: emptyList()
        mAdapter?.setItems(list.filter { !exclude.contains(it.id) })

        setAccountAsDefault = arguments?.getBoolean(ARG_SET_SELECTED_AS_DEFAULT, true) ?: true

        if (scrollList) {
            arguments?.getUUID(ARG_ACCOUNT_ID)?.let {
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
        }
    }

    private fun setSelectedAccount(account: Account?) {
        mAccountSelectionDialogListener?.let {
            if (account != null && setAccountAsDefault) {
                preferenceAccessor.lastUsedAccountId = account.id
            }
            it.invoke(account)
        }
        dismiss()
    }

    private inner class AccountHolder(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        private val accountClick: (Account) -> Unit
    ) :
        RecyclerView.ViewHolder(
            inflater.inflate(
                R.layout.list_item_simple_account,
                parent,
                false
            )
        ) {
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

        init {
            itemView.setOnClickListener { mAccount?.let { accountClick.invoke(it) } }
            //mImageView = itemView.findViewById(R.id.account_image);
            mNameTextView = itemView.findViewById(R.id.account_simple_name)
            mBalanceTextView = itemView.findViewById(R.id.account_simple_balance)
        }
    }

    private inner class AccountAdapter(private val accountClick: (Account) -> Unit) :
        RecyclerView.Adapter<AccountHolder>() {
        private val mAccounts: MutableList<Account> = ArrayList()
        private val mCurrencies: Dictionary<UUID, Currency?> = Hashtable()

        override fun getItemCount(): Int {
            return mAccounts.size
        }

        override fun onBindViewHolder(holder: AccountHolder, position: Int) {
            val account = mAccounts[position]
            var currency = mCurrencies[account.currencyId]
            if (currency == null) {
                currency = mDatabase.currencyDao[account.currencyId] ?: Currency.UNKNOWN
                currency.setPreserveDecimals(preferenceAccessor.preserveDecimals)
                mCurrencies.put(account.currencyId, currency)
            }
            holder.bind(account, currency)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountHolder {
            val layoutInflater = LayoutInflater.from(context)
            return AccountHolder(layoutInflater, parent, accountClick)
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
        private val ARG_SET_SELECTED_AS_DEFAULT =
            AccountSelectionDialogFragment::class.java.name + ".SET_SELECTED_AS_DEFAULT"

        fun select(fragmentManager: FragmentManager, selected: Account?) =
            select(fragmentManager, selected?.id ?: emptyGuid(), null)

        fun select(fragmentManager: FragmentManager, selectedId: UUID) =
            select(fragmentManager, selectedId, null)

        fun selectForGroup(fragmentManager: FragmentManager, exclude: List<UUID>?) =
            select(
                fragmentManager,
                accountId = emptyGuid(),
                exclude = exclude,
                setSelectedAsDefault = false
            )

        fun select(
            fragmentManager: FragmentManager,
            accountId: UUID,
            exclude: List<UUID>?,
            setSelectedAsDefault: Boolean = true
        ) = channelFlow {
            val fragment = AccountSelectionDialogFragment()
            fragment.arguments = Bundle().apply {
                if (accountId.isNotEmpty()) {
                    putUUID(ARG_ACCOUNT_ID, accountId)
                }
                if (!exclude.isNullOrEmpty()) {
                    putStringArray(
                        ARG_EXCLUDE,
                        exclude.map { it.asString() }.toTypedArray()
                    )
                }
                putBoolean(ARG_SET_SELECTED_AS_DEFAULT, setSelectedAsDefault)
            }
            fragment.show(fragmentManager, "AccountSelectionDialog")
            fragment.setOnAccountSelectionDialogListener { account ->
                if (account != null)
                    fragment.lifecycleScope.launch {
                        this@channelFlow.send(account)
                        this@channelFlow.close()
                    }
                else
                    this@channelFlow.close()
            }
            awaitClose()
        }
    }
}
