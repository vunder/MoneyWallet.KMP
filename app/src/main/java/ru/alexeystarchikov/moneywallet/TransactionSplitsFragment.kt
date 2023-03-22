package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import android.util.Log
import android.view.*
import android.view.ContextMenu.ContextMenuInfo
import android.view.View.OnCreateContextMenuListener
import android.widget.TextView
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.databinding.FragmentTransactionSplitsBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Split
import java.util.*

class TransactionSplitsFragment : TransactionFragmentBase(), MenuProvider {
    private var mSplitsAdapter: SplitsAdapter? = null
    private var _binding: FragmentTransactionSplitsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionSplitsBinding.inflate(inflater, container, false)

        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        mSplitsAdapter = SplitsAdapter(viewModel.currency)
        binding.recyclerView.adapter = mSplitsAdapter

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val accountCurrency = viewModel.currencyFlow.onEach {
            it.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(requireContext()))
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                accountCurrency.collectLatest {
                    if (mSplitsAdapter == null) {
                        mSplitsAdapter = SplitsAdapter(it)
                        binding.recyclerView.adapter = mSplitsAdapter
                    } else {
                        mSplitsAdapter?.setCurrency(it)
                    }
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(accountCurrency, viewModel.amountFlow) { currency, amount ->
                    binding.amountValue.text = currency.amountToText(amount)
                }.collectLatest { }
            }
        }

        viewModel.splitsExtra().observe(viewLifecycleOwner) { binding.extraValue.text = it }
        viewModel.splitsSum().observe(viewLifecycleOwner) { binding.sumValue.text = it }
        viewModel.splitsHasExtra().observe(viewLifecycleOwner) {
            val value = if (it) View.VISIBLE else View.GONE
            binding.extraHeadersLayout.visibility = value
            binding.extraValuesLayout.visibility = value
        }
        viewModel.splitsExceeded()
            .observe(viewLifecycleOwner) { binding.extraHeader.setText(if (it) R.string.splits_above_amount else R.string.splits_not_assigned_amount) }
        viewModel.splits().observe(viewLifecycleOwner) { mSplitsAdapter?.splits = it }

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
        viewModel.splitsSplitAmount()
            .observe(viewLifecycleOwner) { menu.findItem(R.id.menu_split_extra)?.isVisible = it }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.menu_split_add -> {
                val fragment = SplitEditDialogFragment.newInstance(
                    null, null,
                    viewModel.newSplitAmount, null, viewModel.currency!!.id
                )
                fragment.setDialogListener { viewModel.addSplit(it) }
                fragment.show(childFragmentManager, "AddSplit")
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
        if (context == null) return
        val fragment = SplitEditDialogFragment.newInstance(split, viewModel.currency!!.id)
        fragment.setDialogListener { viewModel.editSplit(split, it) }
        fragment.show(childFragmentManager, "EditSplit")
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        val position: Int = try {
            mSplitsAdapter!!.position
        } catch (e: Exception) {
            Log.d(TAG, e.localizedMessage, e)
            return super.onContextItemSelected(item)
        }
        val split = mSplitsAdapter!!.mSplits!![position]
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
                val fragment = SplitEditDialogFragment.newInstance(
                    split.categoryId, split.projectId, split.amount,
                    split.memo, viewModel.currency!!.id
                )
                fragment.setDialogListener { viewModel.addSplit(it) }
                fragment.show(childFragmentManager, "DuplicateSplit")
                return true
            }
        }
        return super.onContextItemSelected(item)
    }

    private inner class SplitsAdapter(currency: Currency?) :
        RecyclerView.Adapter<SplitViewHolder>() {
        var mSplits: List<Split>? = ArrayList()
        private var mCurrency: Currency?
        private val mCategories: Dictionary<UUID, String?> = Hashtable()
        private val mProjects: Dictionary<UUID, String> = Hashtable()
        var position = 0

        private fun processCategory(categoryId: UUID) {
            if (context == null) return
            var category = mCategories[categoryId]
            if (category == null) {
                category = database.categoryDao[categoryId]!!.fullName
                mCategories.put(categoryId, category)
            }
        }

        private fun processProject(projectId: UUID) {
            if (context == null) return
            var project = mProjects[projectId]
            if (project == null) {
                project = database.projectDao[projectId]!!.fullName
                mProjects.put(projectId, project ?: "")
            }
        }

        override fun getItemCount(): Int {
            return mSplits!!.size
        }

        override fun onBindViewHolder(holder: SplitViewHolder, position: Int) {
            val split = mSplits!![position]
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
            val layoutInflater = LayoutInflater.from(context)
            return SplitViewHolder(layoutInflater, parent)
        }

        var splits: List<Split>?
            get() = mSplits
            set(list) {
                mSplits = list
                notifyDataSetChanged()
            }

        fun setCurrency(currency: Currency?) {
            mCurrency = currency
            notifyDataSetChanged()
        }

        init {
            mCurrency = currency
        }
    }

    private inner class SplitViewHolder(inflater: LayoutInflater, parent: ViewGroup?) :
        RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_split, parent, false)),
        View.OnClickListener, OnCreateContextMenuListener {
        private val mCategoryView: TextView = itemView.findViewById(R.id.split_category)
        private val mProjectView: TextView = itemView.findViewById(R.id.split_project)
        private val mAmountView: TextView = itemView.findViewById(R.id.split_amount)
        private val mMemoView: TextView = itemView.findViewById(R.id.split_memo)
        private var mSplit: Split? = null

        fun bind(
            split: Split?,
            currency: Currency?,
            categories: Dictionary<UUID, String?>,
            projects: Dictionary<UUID, String>
        ) {
            mSplit = split
            if (mSplit!!.categoryId != null) {
                mCategoryView.text = categories[mSplit!!.categoryId]
            } else {
                mCategoryView.text = getString(R.string.EmptyText)
            }
            if (mSplit!!.projectId != null) {
                mProjectView.text = projects[mSplit!!.projectId]
            } else {
                mProjectView.text = getString(R.string.EmptyText)
            }
            mAmountView.text = currency!!.amountToText(mSplit!!.amount)
            if (mSplit!!.memo != null && mSplit!!.memo!!.trim { it <= ' ' }.isNotEmpty()) {
                mMemoView.text = mSplit!!.memo!!.trim { it <= ' ' }
                mMemoView.visibility = View.VISIBLE
            } else {
                mMemoView.visibility = View.GONE
            }
        }

        override fun onClick(view: View) {
            if (mSplit == null) return
            editSplit(mSplit!!)
        }

        override fun onCreateContextMenu(menu: ContextMenu?, v: View?, menuInfo: ContextMenuInfo?) {
            activity?.menuInflater?.inflate(R.menu.context_menu_split_item, menu)
        }

        init {
            itemView.setOnClickListener(this)
            itemView.setOnCreateContextMenuListener(this)
        }
    }

    companion object {
        private val TAG = TransactionSplitsFragment::class.java.name
        fun newInstance(): TransactionSplitsFragment {
            return TransactionSplitsFragment()
        }
    }
}
