package ru.alexeystarchikov.moneywallet.preferences.csvImport

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dataImport.ImportAccountInfo
import ru.alexeystarchikov.moneywallet.databinding.FragmentCsvImportAccountSettingsBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemCsvAccountMappingBinding
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import javax.inject.Inject

@AndroidEntryPoint
class CsvImportStage3AccountSettingsFragment : FragmentBase() {
    private val mViewModel: CsvImportViewModel by activityViewModels()

    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private var _binding: FragmentCsvImportAccountSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCsvImportAccountSettingsBinding.inflate(inflater, container, false)
        binding.accountMappings.apply {
            layoutManager = LinearLayoutManager(context)
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launch {
            combine(
                mDatabase.currencyDao.observeAll(),
                mDatabase.accountDao.all
            ) { currencies, accounts ->
                Pair(currencies, accounts)
            }.collect {
                binding.accountMappings.adapter = AccountsMappingAdapter(it.first, it.second)

                viewLifecycleOwner.lifecycleScope.launch {
                    repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        mViewModel.accountsMapping.collect { accountsInfo ->
                            (binding.accountMappings.adapter as AccountsMappingAdapter).submitList(
                                accountsInfo
                            )
                        }
                    }
                }
            }
        }
    }

    private class ImportAccountHolder(
        private val binding: ListItemCsvAccountMappingBinding,
        private val allCurrencies: List<Currency>,
        private val allAccounts: List<Account>
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(info: ImportAccountInfo) {
            binding.sourceName.text = info.sourceName
            binding.useExistingAccount.isChecked = info.useExistingAccount
            binding.useExistingAccount.setOnCheckedChangeListener { _, _ -> refreshState() }
            refreshState()
            binding.type.setSelection(info.type.ordinal)
            binding.type.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    info.type =
                        if (position < 8) AccountType.fromInt(position) else AccountType.Other
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
            (binding.name.tag as? TextWatcher)?.let {
                binding.name.removeTextChangedListener(it)
            }
            binding.name.setText(info.name)
            val nameTextWatcher: TextWatcher = object : TextWatcher {
                override fun beforeTextChanged(
                    charSequence: CharSequence,
                    i: Int,
                    i1: Int,
                    i2: Int
                ) {
                }

                override fun onTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {
                    info.name = charSequence.toString()
                }

                override fun afterTextChanged(editable: Editable) {}
            }
            binding.name.addTextChangedListener(nameTextWatcher)
            binding.name.tag = nameTextWatcher

            binding.currency.setSelection(allCurrencies.indexOfFirst { it.id == info.currency.id })
            binding.currency.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    info.currency = allCurrencies[position]
                    binding.initialBalance.text = info.currency.amountToText(info.startBalance)
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }

            binding.initialBalance.text = info.currency.amountToText(info.startBalance)
            binding.initialBalance.setOnClickListener {
                CoroutineScope(Dispatchers.Main).launch {
                    val context = it.context.applicationContext
                    val app = context as App
                    AmountDialogFragment.compute(
                        /// TODO: Will fail!!!
                        (app.activity!! as AppCompatActivity).supportFragmentManager,
                        info.startBalance,
                        info.currency,
                        false
                    ).collect { amount ->
                        info.startBalance = amount
                        binding.initialBalance.text = info.currency.amountToText(amount)
                    }
                }
            }

            (binding.description.tag as? TextWatcher)?.let {
                binding.description.removeTextChangedListener(it)
            }
            binding.description.setText(info.description)
            val descriptionTextWatcher: TextWatcher = object : TextWatcher {
                override fun beforeTextChanged(
                    charSequence: CharSequence,
                    i: Int,
                    i1: Int,
                    i2: Int
                ) {
                }

                override fun onTextChanged(charSequence: CharSequence, i: Int, i1: Int, i2: Int) {
                    info.name = charSequence.toString()
                }

                override fun afterTextChanged(editable: Editable) {}
            }
            binding.description.addTextChangedListener(descriptionTextWatcher)
            binding.description.tag = descriptionTextWatcher

            binding.existingAccount.setSelection(allAccounts.indexOfFirst { it.id == info.existingAccount.id })
            binding.existingAccount.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>?,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        info.existingAccount = allAccounts[position]
                    }

                    override fun onNothingSelected(parent: AdapterView<*>?) {}
                }
        }

        private fun refreshState() {
            binding.newAccountLayout.visibility = if (binding.useExistingAccount.isChecked)
                View.GONE
            else
                View.VISIBLE
            binding.existingAccount.visibility = if (binding.useExistingAccount.isChecked)
                View.VISIBLE
            else
                View.GONE
        }

        init {
            val context = binding.root.context
            val accountTypeAdapter = ArrayAdapter(
                context, android.R.layout.simple_list_item_1, arrayOf(
                    context.getString(R.string.account_type_cash),
                    context.getString(R.string.account_type_bankaccount),
                    context.getString(R.string.account_type_debitcard),
                    context.getString(R.string.account_type_creditcard),
                    context.getString(R.string.account_type_credit),
                    context.getString(R.string.account_type_investments),
                    context.getString(R.string.account_type_loan),
                    context.getString(R.string.account_type_deposit),
                    context.getString(R.string.account_type_other)
                )
            )
            binding.type.adapter = accountTypeAdapter

            val currencyAdapter = ArrayAdapter(
                context,
                android.R.layout.simple_list_item_1,
                allCurrencies.map { "${it.isoCode}, ${it.suffix}" }
            )
            binding.currency.adapter = currencyAdapter

            val accountAdapter = ArrayAdapter(
                context,
                android.R.layout.simple_list_item_1,
                allAccounts.map { it.name }
            )
            binding.existingAccount.adapter = accountAdapter
        }
    }

    private class AccountsMappingAdapter(
        private val allCurrencies: List<Currency>,
        private val allAccounts: List<Account>
    ) :
        ListAdapter<ImportAccountInfo, ImportAccountHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<ImportAccountInfo>() {
                override fun areItemsTheSame(
                    oldItem: ImportAccountInfo,
                    newItem: ImportAccountInfo
                ) =
                    oldItem.sourceName == newItem.sourceName

                override fun areContentsTheSame(
                    oldItem: ImportAccountInfo,
                    newItem: ImportAccountInfo
                ) =
                    oldItem.sourceName == newItem.sourceName
                            && oldItem.allowSelectExistingAccount == newItem.allowSelectExistingAccount
                            && oldItem.canUseExistingAccount == newItem.canUseExistingAccount
                            && oldItem.useExistingAccount == newItem.useExistingAccount
                            && oldItem.existingAccount == newItem.existingAccount
                            && oldItem.name == newItem.name
                            && oldItem.type == newItem.type
                            && oldItem.currency == newItem.currency
                            && oldItem.description == newItem.description
                            && oldItem.isOpen == newItem.isOpen
                            && oldItem.startBalance == newItem.startBalance
                            && oldItem.startBalanceDate == newItem.startBalanceDate
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImportAccountHolder {
            val inflater = LayoutInflater.from(parent.context)
            return ImportAccountHolder(
                ListItemCsvAccountMappingBinding.inflate(
                    inflater,
                    parent,
                    false
                ),
                allCurrencies,
                allAccounts
            )
        }

        override fun onBindViewHolder(holder: ImportAccountHolder, position: Int) {
            val info = currentList[position]
            holder.bind(info)
        }
    }
}
