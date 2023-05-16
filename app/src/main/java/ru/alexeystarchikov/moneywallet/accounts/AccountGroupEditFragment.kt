package ru.alexeystarchikov.moneywallet.accounts

import android.annotation.SuppressLint
import android.content.DialogInterface
import android.os.Bundle
import android.view.*
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dialogs.AccountSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.viewModels.AccountGroupEditViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountGroupEditBinding
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class AccountGroupEditFragment : FragmentBase() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private lateinit var mAdapter: AccountAdapter
    private var mGroupId = emptyGuid()
    private val mViewModel: AccountGroupEditViewModel by activityViewModels()
    private var _binding: FragmentAccountGroupEditBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mGroupId = arguments?.getUUID(ARG_ACCOUNT_GROUP_ID) ?: emptyGuid()

        activity?.setTitle(if (mGroupId.isNotEmpty()) R.string.account_group_edit_title else R.string.account_group_create_title)

        mViewModel.setGroupId(mGroupId)

        requireActivity().onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (mViewModel.hadChanged()) {
                AlertDialog.Builder(requireActivity())
                    .setTitle(R.string.account_group_edit_has_changed)
                    .setMessage(R.string.account_group_edit_cancel_changes)
                    .setPositiveButton(
                        R.string.account_group_edit_confirm_cancel
                    ) { _: DialogInterface?, _: Int ->
                        mViewModel.discardChanges()
                        this.remove()
                        activity?.onBackPressedDispatcher?.onBackPressed()
                    }
                    .setNegativeButton(R.string.dialog_no, null)
                    .show()
            } else {
                this.remove()
                activity?.onBackPressedDispatcher?.onBackPressed()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAccountGroupEditBinding.inflate(inflater, container, false)

        binding.accountGroupAccounts.layoutManager = LinearLayoutManager(context)
        binding.accountGroupAddAccount.setOnClickListener { addAccount() }
        binding.accountGroupSave.setOnClickListener { saveGroup() }

        ViewCompat.setTransitionName(binding.accountGroupName, "group_name")
//        ViewCompat.setTransitionName(binding.accountGroupAccounts, "accounts")

        return binding.root
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.account_group_edit_delete) {
            val position = try {
                mAdapter.position
            } catch (e: Exception) {
                return super.onContextItemSelected(item)
            }
            val account = mAdapter.currentList[position]
            mViewModel.deleteAccount(account)
            return true
        }
        return super.onContextItemSelected(item)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun addAccount() {
        val ids = mViewModel.accounts().value.map { it.id }
        lifecycleScope.launch {
            AccountSelectionDialogFragment.select(parentFragmentManager, ids)
                .collect { mViewModel.addAccount(it) }
        }
    }

    private fun saveGroup() {
        if (mViewModel.name().value.isBlank()) {
            binding.accountGroupName.error = getString(R.string.account_group_edit_name_empty_error)
            return
        } else {
            binding.accountGroupName.error = null
        }
        mViewModel.save()
        activity?.onBackPressedDispatcher?.onBackPressed()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    binding.accountGroupName.collectLatestChange(mViewModel::raiseName)
                }
                launch {
                    mViewModel.name().collect { text ->
                        val name = binding.accountGroupName.text?.toString() ?: ""
                        if (text != name)
                            binding.accountGroupName.setText(text)
                    }
                }
                launch {
                    combine(
                        mViewModel.currencies.onEach { list ->
                            val preserveDecimals =
                                PreferencesHelper.getPreserveDecimals(requireContext())
                            list.forEach { it.setPreserveDecimals(preserveDecimals) }
                            mAdapter = AccountAdapter(list.associateBy { it.id }) { menu ->
                                activity?.menuInflater?.inflate(
                                    R.menu.context_menu_group_edit_account_item,
                                    menu
                                )
                            }
                            binding.accountGroupAccounts.adapter = mAdapter
                        },
                        mViewModel.accounts()
                    ) { _, accounts -> accounts }.collect {
                        mAdapter.submitList(it)
                        _binding?.noAccounts?.visibility =
                            if (it.isEmpty()) View.VISIBLE else View.GONE
                    }
                }
            }
        }
    }

    private open class AccountHolder(
        onContextMenu: (ContextMenu?) -> Unit,
        inflater: LayoutInflater,
        parent: ViewGroup?,
    ) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_account, parent, false)) {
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
            if (account.hasImage()) {
//                val bmp = BitmapFactory.decodeByteArray(account.image, 0,
//                        account.image?.size ?: 0)
                try {
                    val bmp = decodeSampledBitmapFromResource(account.image!!, 100, 100)
                    mImageView.setImageBitmap(bmp)
                } catch (exception: Throwable) {
//                    val properties: MutableMap<String, String> = HashMap()
//                    properties["Source"] = "AccountGroupEditFragment AccountHolder.bind"
//                    properties["Image size"] = account.image?.size?.toString() ?: ""
//                    CrashesHelper.logError(exception, properties, listOf(ErrorAttachmentLog.attachmentWithBinary(account.image, "image.dat", "application/octet-stream")))
                    mImageView.setImageResource(account.type.getImageResource())
                }
            } else {
                mImageView.setImageResource(account.type.getImageResource())
            }
            mStatusTextView.visibility = if (account.isOpen) View.GONE else View.VISIBLE
            mNameTextView.text = account.name
            when (account.type) {
                AccountType.BankAccount -> mTypeTextView.setText(R.string.account_type_bankaccount)
                AccountType.Cash -> mTypeTextView.setText(R.string.account_type_cash)
                AccountType.Credit -> mTypeTextView.setText(R.string.account_type_credit)
                AccountType.CreditCard -> mTypeTextView.setText(R.string.account_type_creditcard)
                AccountType.DebitCard -> mTypeTextView.setText(R.string.account_type_debitcard)
                AccountType.Investments -> mTypeTextView.setText(R.string.account_type_investments)
                AccountType.Loan -> mTypeTextView.setText(R.string.account_type_loan)
                AccountType.Deposit -> mTypeTextView.setText(R.string.account_type_deposit)
                AccountType.Other -> mTypeTextView.setText(R.string.account_type_other)
            }
            mBalanceTextView.text = currency!!.amountToText(account.balance)
            if (account.balance!! < BigDecimal.ZERO) {
                mBalanceTextView.setTextColor(
                    ContextCompat.getColor(
                        itemView.context,
                        R.color.accountNegativeBalance
                    )
                )
            } else {
                mBalanceTextView.setTextColor(
                    ContextCompat.getColor(
                        itemView.context,
                        R.color.accountPositiveBalance
                    )
                )
            }
        }

        init {
            itemView.setOnCreateContextMenuListener { menu, _, _ -> onContextMenu(menu) }
        }
    }

    private class LoanAccountHolder(
        onContextMenu: (ContextMenu?) -> Unit,
        inflater: LayoutInflater,
        parent: ViewGroup?
    ) : AccountHolder(onContextMenu, inflater, parent) {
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

    private class AccountAdapter(
        private val mCurrencies: Map<UUID, Currency>,
        private val onContextMenu: (ContextMenu?) -> Unit
    ) : ListAdapter<Account, AccountHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<Account>() {
                override fun areItemsTheSame(
                    oldItem: Account,
                    newItem: Account
                ) =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(
                    oldItem: Account,
                    newItem: Account
                ) = oldItem.name == newItem.name
                        && oldItem.type == newItem.type
                        && oldItem.balance == newItem.balance
                        && oldItem.description == newItem.description
                        && oldItem.isOpen == newItem.isOpen
                        && oldItem.isConsiderBalance == newItem.isConsiderBalance
                        && oldItem.currencyId == newItem.currencyId
                        && oldItem.additionalInfo == newItem.additionalInfo
            }
        }

        var position = 0

        @SuppressLint("ClickableViewAccessibility")
        override fun onBindViewHolder(holder: AccountHolder, position: Int) {
            val account = getItem(position)
            val currency = mCurrencies[account.currencyId]
            holder.bind(account, currency)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AccountHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            val viewHolder: AccountHolder = if (AccountType.fromInt(viewType) == AccountType.Loan) {
                LoanAccountHolder(onContextMenu, layoutInflater, parent)
            } else {
                AccountHolder(onContextMenu, layoutInflater, parent)
            }
            viewHolder.itemView.setOnLongClickListener {
                position = viewHolder.bindingAdapterPosition
                false
            }
            return viewHolder
        }

        override fun getItemViewType(position: Int): Int {
            return getItem(position).type.int
        }
    }

    companion object {
        private const val ARG_ACCOUNT_GROUP_ID = "ARG_ACCOUNT_GROUP_ID"

        fun newInstance(accountGroupId: UUID): AccountGroupEditFragment =
            AccountGroupEditFragment().apply {
                arguments = bundleOf(ARG_ACCOUNT_GROUP_ID to accountGroupId.asString())
            }
    }
}
