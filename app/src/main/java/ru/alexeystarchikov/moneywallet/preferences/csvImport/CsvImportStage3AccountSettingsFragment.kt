package ru.alexeystarchikov.moneywallet.preferences.csvImport

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.dataImport.ImportAccountInfo
import ru.alexeystarchikov.moneywallet.databinding.FragmentCsvImportAccountSettingsBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemCsvAccountMappingBinding
import ru.alexeystarchikov.moneywallet.models.AccountType

class CsvImportStage3AccountSettingsFragment : FragmentBase() {
    private val mViewModel: CsvImportViewModel by activityViewModels()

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
            adapter = AccountsMappingAdapter()
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.accountsMapping.collect {
                    (binding.accountMappings.adapter as AccountsMappingAdapter).submitList(it)
                }
            }
        }
    }

    private class ImportAccountHolder(
        private val binding: ListItemCsvAccountMappingBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(info: ImportAccountInfo) {
            binding.sourceName.text = info.sourceName
            binding.type.setSelection(info.type.ordinal)
            binding.name.setText(info.name)
//            binding.currency.setSelection(info.currency)
            binding.initialBalance.text = info.currency.amountToText(info.startBalance)
            binding.description.setText(info.description)
        }

        init {
            val adapter = ArrayAdapter(
                binding.root.context,
                android.R.layout.simple_list_item_1,
                AccountType.values().map { it.toString() }
            )
            binding.type.adapter = adapter
        }
    }

    private class AccountsMappingAdapter : ListAdapter<ImportAccountInfo, ImportAccountHolder>(callback) {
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
            return ImportAccountHolder(ListItemCsvAccountMappingBinding.inflate(inflater, parent, false))
        }

        override fun onBindViewHolder(holder: ImportAccountHolder, position: Int) {
            val info = currentList[position]
            holder.bind(info)
        }
    }
}
