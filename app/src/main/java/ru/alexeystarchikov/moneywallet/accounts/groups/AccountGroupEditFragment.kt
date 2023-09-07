package ru.alexeystarchikov.moneywallet.accounts.groups

import android.content.DialogInterface
import android.graphics.Canvas
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.AccountAdapter
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountGroupEditBinding
import ru.alexeystarchikov.moneywallet.dialogs.AccountSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.TouchHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import java.util.UUID
import javax.inject.Inject
import kotlin.math.abs

@AndroidEntryPoint
class AccountGroupEditFragment : FragmentBase(), TouchHelper.ActionCompletionContract {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private lateinit var mAdapter: AccountAdapter
    private val mViewModel: AccountGroupEditViewModel by activityViewModels()
    private var _binding: FragmentAccountGroupEditBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val groupId = arguments?.getUUID(ARG_ACCOUNT_GROUP_ID) ?: emptyGuid()

        activity?.setTitle(if (groupId.isNotEmpty()) R.string.account_group_edit_title else R.string.account_group_create_title)
        mViewModel.setGroupId(groupId)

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

        binding.accountGroupAddAccount.setOnClickListener { addAccount() }
        binding.accountGroupSave.setOnClickListener { saveGroup() }

        /// TODO: Remove @string/account_group_edit_delete_account
        mAdapter = AccountAdapter().apply {
            binding.accountGroupAccounts.adapter = this
//            val helper = TouchHelper(this@AccountGroupEditFragment)
//            ItemTouchHelper(helper).apply {
//                attachToRecyclerView(binding.accountGroupAccounts)
//            }
            val touchCallback = object : ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP or ItemTouchHelper.DOWN,
                ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
            ) {
                override fun onMove(
                    recyclerView: RecyclerView,
                    viewHolder: RecyclerView.ViewHolder,
                    target: RecyclerView.ViewHolder
                ): Boolean {
                    mViewModel.moveAccount(
                        viewHolder.bindingAdapterPosition,
                        target.bindingAdapterPosition
                    )
                    return true
                }

                override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) =
                    mViewModel.deleteAccount(this@apply.mAccounts[viewHolder.bindingAdapterPosition])

                override fun onChildDraw(canvas: Canvas,
                                         recyclerView: RecyclerView,
                                         viewHolder: RecyclerView.ViewHolder,
                                         dX: Float,
                                         dY: Float,
                                         actionState: Int,
                                         isCurrentlyActive: Boolean) {
                    if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
                        val alpha = 1 - abs(dX) / recyclerView.width
                        viewHolder.itemView.alpha = alpha
                    }
                    super.onChildDraw(canvas, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
                }
            }
            ItemTouchHelper(touchCallback).apply {
                attachToRecyclerView(binding.accountGroupAccounts)
            }
        }

        ViewCompat.setTransitionName(binding.accountGroupName, "group_name")
//        ViewCompat.setTransitionName(binding.accountGroupAccounts, "accounts")

        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun addAccount() {
        lifecycleScope.launch {
            val ids = mViewModel.uiState.first().accounts.map { it.account.id }
            AccountSelectionDialogFragment.selectForGroup(parentFragmentManager, ids)
                .collect { mViewModel.addAccount(it) }
        }
    }

    private fun saveGroup() {
        if (binding.accountGroupName.text.isNullOrBlank()) {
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
                    binding.accountGroupName.collectLatestChange(mViewModel::setName)
                }
                launch {
                    mViewModel.uiState.debounce(100).collect {
                        Log.d("accounts", "Accounts group uiState: $it")
                        val name = binding.accountGroupName.text?.toString() ?: ""
                        if (it.name != name)
                            binding.accountGroupName.setText(it.name)

                        val preserveDecimals =
                            PreferencesHelper.getPreserveDecimals(requireContext())
                        it.accounts.forEach { i -> i.currency.setPreserveDecimals(preserveDecimals) }

                        mAdapter.setItems(it.accounts)
                        _binding?.noAccounts?.visibility =
                            if (it.accounts.isEmpty()) View.VISIBLE else View.GONE
                    }
                }
            }
        }
    }

    override fun onViewMoved(oldPosition: Int, newPosition: Int) =
        mViewModel.moveAccount(oldPosition, newPosition)

    override fun onViewSwiped(position: Int) {
//        TODO("Not yet implemented")
    }

    companion object {
        private const val ARG_ACCOUNT_GROUP_ID = "ARG_ACCOUNT_GROUP_ID"

        fun newInstance(accountGroupId: UUID): AccountGroupEditFragment =
            AccountGroupEditFragment().apply {
                arguments = bundleOf(ARG_ACCOUNT_GROUP_ID to accountGroupId.asString())
            }
    }
}
