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
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dataImport.DataField
import ru.alexeystarchikov.moneywallet.dataImport.FieldPositionInfo
import ru.alexeystarchikov.moneywallet.databinding.FragmentCsvImportFileParametersBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemCsvFieldMappingBinding
import ru.alexeystarchikov.moneywallet.preferences.csv_import.application.CsvImportViewModel
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow

class CsvImportStage2FileParametersFragment : FragmentBase() {
    private val mViewModel: CsvImportViewModel by activityViewModels()

    private var _binding: FragmentCsvImportFileParametersBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCsvImportFileParametersBinding.inflate(inflater, container, false)
        binding.columnMappings.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = FieldsMappingAdapter()
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.clearDatabase.collect {
                    binding.clearDatabase.isChecked = it
                }
            }
        }
        binding.clearDatabase.setOnCheckedChangeListener { _, isChecked ->
            mViewModel.setClearDatabase(
                isChecked
            )
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.skipFirstRow.collect {
                    binding.skipFirstRow.isChecked = it
                }
            }
        }
        binding.skipFirstRow.setOnCheckedChangeListener { _, isChecked ->
            mViewModel.setSkipFirstRow(
                isChecked
            )
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.separator.collect {
                    binding.separator.editText?.setText(it)
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                binding.separator.editText?.textChangesFlow()?.collect {
                    mViewModel.setSeparator(it)
                    binding.separator.error = if (it.isBlank())
                        getString(R.string.prefs_database_import_from_csv_parameters_data_separator_empty_error)
                    else
                        null
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mViewModel.fieldsMapping.collect {
                    (binding.columnMappings.adapter as FieldsMappingAdapter).submitList(it)
                }
            }
        }
    }

    private class FieldMappingHolder(
        private val binding: ListItemCsvFieldMappingBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(field: FieldPositionInfo) {
            binding.column.text = field.value
            binding.field.setSelection(field.field.ordinal)
        }

        init {
            val adapter = ArrayAdapter(
                binding.root.context,
                android.R.layout.simple_list_item_1,
                DataField.entries.map { it.toString() }
            )
            binding.field.adapter = adapter
        }
    }

    private class FieldsMappingAdapter :
        ListAdapter<FieldPositionInfo, FieldMappingHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<FieldPositionInfo>() {
                override fun areItemsTheSame(
                    oldItem: FieldPositionInfo,
                    newItem: FieldPositionInfo
                ) =
                    oldItem.value == newItem.value

                override fun areContentsTheSame(
                    oldItem: FieldPositionInfo,
                    newItem: FieldPositionInfo
                ) =
                    oldItem.value == newItem.value
                            && oldItem.field == newItem.field
                            && oldItem.position == newItem.position
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FieldMappingHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return FieldMappingHolder(ListItemCsvFieldMappingBinding.inflate(layoutInflater, parent, false))
        }

        override fun onBindViewHolder(holder: FieldMappingHolder, position: Int) {
            val fieldMapping = currentList[position]
            holder.bind(fieldMapping)
        }
    }
}
