package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import android.util.Log
import android.view.ContextMenu
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentTransactionSplitsBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemSplitBinding
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Split
import java.util.Dictionary
import java.util.Hashtable
import java.util.UUID

class TransactionSplitsFragment : TransactionFragmentBase(), MenuProvider {
    private lateinit var _splitsAdapter: SplitsAdapter
    private var _binding: FragmentTransactionSplitsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionSplitsBinding.inflate(inflater, container, false)

        _splitsAdapter = SplitsAdapter(::editSplit, database) { menu ->
            activity?.menuInflater?.inflate(R.menu.context_menu_split_item, menu)
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = _splitsAdapter

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val accountCurrency = viewModel.currencyFlow.onEach {
            it.setPreserveDecimals(transactionPreferenceAccessor.preserveDecimals)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    accountCurrency
                        .onEach(_splitsAdapter::setCurrency)
                        .flatMapMerge { viewModel.splits() }
                        .collect(_splitsAdapter::submitList)
                }
                launch {
                    combine(accountCurrency, viewModel.amountFlow) { currency, amount ->
                        binding.amountValue.text = currency.amountToText(amount)
                    }.collect()
                }
                launch {
                    combine(accountCurrency, viewModel.splitsExtra()) { currency, amount ->
                        binding.extraValue.text = currency.amountToText(amount)
                    }.collect()
                }
                launch {
                    combine(accountCurrency, viewModel.splitsSum()) { currency, amount ->
                        binding.sumValue.text = currency.amountToText(amount)
                    }.collect()
                }
                launch {
                    viewModel.splitsHasExtra().collect {
                        val value = if (it) View.VISIBLE else View.GONE
                        binding.extraHeadersLayout.visibility = value
                        binding.extraValuesLayout.visibility = value
                    }
                }
                launch {
                    viewModel.splitsExceeded()
                        .collect { binding.extraHeader.setText(if (it) R.string.splits_above_amount else R.string.splits_not_assigned_amount) }
                }
                launch { }
            }
        }

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
        requireActivity().supportFragmentManager.addOnBackStackChangedListener {
            val count = requireActivity().supportFragmentManager.backStackEntryCount
            if (count > 0) {
                requireActivity().removeMenuProvider(this)
            } else {
                requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        var fragment = childFragmentManager.findFragmentByTag("AddSplit")
        if (fragment != null) {
            (fragment as SplitEditDialogFragment).setDialogListener { viewModel.addSplit(it) }
        } else {
            fragment = childFragmentManager.findFragmentByTag("DuplicateSplit")
            if (fragment != null) {
                (fragment as SplitEditDialogFragment).setDialogListener { viewModel.addSplit(it) }
//            } else {
//                fragment = childFragmentManager.findFragmentByTag("EditSplit")
//                if (fragment != null) {
////                    ((SplitEditDialogFragment) fragment).setDialogListener(s -> mViewModel.editSplit(split, s));
//                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_transaction_splits, menu)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.splitsSplitAmount()
                    .collect { menu.findItem(R.id.menu_split_extra)?.isVisible = it }
            }
        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.menu_split_add -> {
                lifecycleScope.launch {
                    viewModel.currencyFlow
                        .take(1)
                        .collect { currency ->
                            val fragment = SplitEditDialogFragment.newInstance(
                                null, null,
                                viewModel.newSplitAmount, null, currency.id
                            )
                            fragment.setDialogListener { viewModel.addSplit(it) }
                            fragment.show(childFragmentManager, "AddSplit")
                        }
                }
            }

            R.id.menu_split_extra_equal ->
                // Split amount extra between all splits
                viewModel.shareSplit()

            R.id.menu_split_extra_change_amount ->
                // Split amount extra between all splits
                viewModel.changeAmountToSplitSum()

            R.id.menu_split_extra_new_split ->
                // Create new splits with the rest of amount
                viewModel.newSplitWithExtra()
        }

        return false
    }

    private fun editSplit(split: Split) {
        lifecycleScope.launch {
            viewModel.currencyFlow
                .take(1)
                .collect { currency ->
                    val fragment =
                        SplitEditDialogFragment.newInstance(split, currency.id)
                    fragment.setDialogListener { viewModel.editSplit(split, it) }
                    fragment.show(childFragmentManager, "EditSplit")
                }
        }
    }

    private fun duplicateSplit(split: Split) {
        lifecycleScope.launch {
            viewModel.currencyFlow
                .take(1)
                .collect { currency ->
                    val fragment = SplitEditDialogFragment.newInstance(
                        split.categoryId, split.projectId, split.amount,
                        split.memo, currency.id
                    )
                    fragment.setDialogListener { viewModel.addSplit(it) }
                    fragment.show(childFragmentManager, "DuplicateSplit")
                }
        }
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        val position: Int = try {
            _splitsAdapter.position
        } catch (e: Exception) {
            Log.d(TAG, e.localizedMessage, e)
            return super.onContextItemSelected(item)
        }
        val split = _splitsAdapter.currentList[position]
        when (item.itemId) {
            R.id.split_item_menu_edit -> {
                editSplit(split)
                return true
            }

            R.id.split_item_menu_delete -> {
                viewModel.deleteSplit(split)
                return true
            }

            R.id.split_item_menu_duplicate -> {
                duplicateSplit(split)
                return true
            }
        }
        return super.onContextItemSelected(item)
    }

    private class SplitsAdapter(
        private val editClick: (Split) -> Unit,
        private val database: MoneyWalletDatabase,
        private val onContextMenu: (ContextMenu?) -> Unit
    ) : ListAdapter<Split, SplitViewHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<Split>() {
                override fun areItemsTheSame(oldItem: Split, newItem: Split) =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(oldItem: Split, newItem: Split) =
                    oldItem.amount.subtract(newItem.amount).abs().toDouble() > 1e-6
                            && oldItem.categoryId == newItem.categoryId
                            && oldItem.projectId == newItem.projectId
                            && oldItem.memo == newItem.memo
            }
        }

        private lateinit var mCurrency: Currency
        private val mCategories: Dictionary<UUID, String?> = Hashtable()
        private val mProjects: Dictionary<UUID, String> = Hashtable()
        var position = 0

        private fun processCategory(categoryId: UUID) {
            var category = mCategories[categoryId]
            if (category == null) {
                category = database.categoryDao[categoryId]!!.fullName
                mCategories.put(categoryId, category)
            }
        }

        private fun processProject(projectId: UUID) {
            var project = mProjects[projectId]
            if (project == null) {
                project = database.projectDao[projectId]!!.fullName
                mProjects.put(projectId, project ?: "")
            }
        }

        override fun onBindViewHolder(holder: SplitViewHolder, position: Int) {
            val split = getItem(position)
            if (split.categoryId != null) {
                processCategory(split.categoryId!!)
            }
            if (split.projectId != null) {
                processProject(split.projectId!!)
            }
            holder.bind(split, mCurrency, mCategories, mProjects)
            holder.itemView.setOnLongClickListener {
                this.position = holder.bindingAdapterPosition
                false
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SplitViewHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return SplitViewHolder(
                ListItemSplitBinding.inflate(layoutInflater, parent, false),
                editClick,
                onContextMenu
            )
        }

        fun setCurrency(currency: Currency) {
            mCurrency = currency
        }
    }

    private class SplitViewHolder(
        private val binding: ListItemSplitBinding,
        private val editClick: (Split) -> Unit,
        private val onContextMenu: (ContextMenu?) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        private lateinit var mSplit: Split

        fun bind(
            split: Split,
            currency: Currency,
            categories: Dictionary<UUID, String?>,
            projects: Dictionary<UUID, String>
        ) {
            mSplit = split
            if (mSplit.categoryId != null) {
                binding.splitCategory.text = categories[mSplit.categoryId]
            } else {
                binding.splitCategory.setText(R.string.EmptyText)
            }
            if (mSplit.projectId != null) {
                binding.splitProject.text = projects[mSplit.projectId]
            } else {
                binding.splitProject.setText(R.string.EmptyText)
            }
            binding.splitAmount.text = currency.amountToText(mSplit.amount)
            if (mSplit.memo != null && mSplit.memo!!.trim { it <= ' ' }.isNotEmpty()) {
                binding.splitMemo.text = mSplit.memo!!.trim { it <= ' ' }
                binding.splitMemo.visibility = View.VISIBLE
            } else {
                binding.splitMemo.visibility = View.GONE
            }
        }

        init {
            itemView.setOnClickListener { editClick(mSplit) }
            itemView.setOnCreateContextMenuListener { menu, _, _ -> onContextMenu(menu) }
        }
    }

    companion object {
        private val TAG = TransactionSplitsFragment::class.java.name

        fun newInstance(): TransactionSplitsFragment {
            return TransactionSplitsFragment()
        }
    }
}
