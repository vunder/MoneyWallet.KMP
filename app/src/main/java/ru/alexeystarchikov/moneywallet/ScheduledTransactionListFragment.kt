package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.StickyLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.databinding.FragmentScheduledTransactionsBinding
import ru.alexeystarchikov.moneywallet.dialogs.SchedulePostponeDialogFragment
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions.ScheduledTransactionAdapter
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.ScheduledTransactionHistoryActivity
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import ru.alexeystarchikov.moneywallet.viewModels.ScheduledTransactionsViewModel
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

@AndroidEntryPoint
class ScheduledTransactionListFragment : FragmentBase() {
    private var _binding: FragmentScheduledTransactionsBinding? = null
    private val binding get() = _binding!!
    private var mAdapter: ScheduledTransactionAdapter? = null
    private val contract =
        registerForActivityResult<UUID, String>(ScheduleEditActivityContract()) { }
    private lateinit var sdf: SimpleDateFormat
    private val mEventsReceiver = EventsReceiver()
    private val mNotificationsFlow = MutableSharedFlow<String>()
    private val mViewModel: ScheduledTransactionsViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScheduledTransactionsBinding.inflate(inflater, container, false)

        // Inflate the layout for this fragment
        binding.scheduledTransactionRecyclerView.addOnScrollListener(object :
            RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) _binding?.buttonAdd?.show()
                super.onScrollStateChanged(recyclerView, newState)
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0 || dy < 0 && _binding?.buttonAdd?.isShown == true) _binding?.buttonAdd?.hide()
            }
        })
        binding.buttonAdd.setOnClickListener {
            if (mViewModel.hasNoAccounts()) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.transaction_create_title)
                    .setMessage(R.string.transaction_cannot_create_without_accounts)
                    .setPositiveButton(R.string.dialog_ok, null)
                    .show()
                return@setOnClickListener
            }

            val scheduledTransactionIntent =
                TransactionActivity.newScheduledIntent(requireContext(), emptyGuid())
            startActivity(scheduledTransactionIntent)
        }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    mViewModel.mainCurrency
                        .filter { _binding != null }
                        .collect { mainCurrency ->
                            val preserveDecimals =
                                PreferencesHelper.getPreserveDecimals(requireContext())
                            mainCurrency.setPreserveDecimals(preserveDecimals)
                            mAdapter = ScheduledTransactionAdapter(
                                mainCurrency,
                                PreferencesHelper.getTransactionDateFormat(requireContext()),
                                { id -> contract.launch(id) },
                                { details ->
                                    requireActivity().supportFragmentManager.let {
                                        ScheduledTransactionMenuBottomSheetFragment.newInstance(
                                            details
                                        )
                                            .apply {
                                                onEdit = ::edit
                                                onExecute = ::execute
                                                onEditAndExecute = ::editAndExecute
                                                onSkip = ::skip
                                                onPostpone = ::postpone
                                                onDelete = ::delete
                                                onDuplicate = ::duplicate
                                                onShowHistory = ::showHistory
                                                show(it, tag)
                                            }
                                    }
                                }
                            )
                            _binding?.scheduledTransactionRecyclerView?.apply {
                                layoutManager =
                                    StickyLayoutManager(
                                        context,
                                        mAdapter
                                    ).apply { elevateHeaders(true) }
                                adapter = mAdapter
                            }
                        }
                }

                launch {
                    merge(
                        flowOf("ScheduledTransaction"),
                        mNotificationsFlow
                    )
                        .flatMapLatest { mViewModel.schedule }
                        .onEach {
                            val preserveDecimals =
                                PreferencesHelper.getPreserveDecimals(requireContext())
                            it.forEach { i -> i.currency?.setPreserveDecimals(preserveDecimals) }
                        }
                        .collect {
                            mAdapter?.setItems(it, requireContext())
                            binding.noScheduledTransactions.visibility =
                                if (it.isNotEmpty()) View.GONE else View.VISIBLE
                        }
                }
            }
        }

        mEventsReceiver
//            .bindLifecycle(this)
            .subscribe<SyncNotification> {
                if (it.tableName == "ScheduledTransaction")
                    mNotificationsFlow.emit(it.tableName)
            }
    }

    override fun onResume() {
        super.onResume()
        sdf = SimpleDateFormat(
            PreferencesHelper.getTransactionDateFormat(requireContext()),
            Locale.getDefault()
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun edit(transaction: ScheduledTransactionDetails) {
        val scheduledTransactionIntent =
            TransactionActivity.newScheduledIntent(requireContext(), transaction.transaction.id)
        startActivity(scheduledTransactionIntent)
    }

    private fun execute(transaction: ScheduledTransactionDetails) {
        val confirmExecution = PreferenceManager.getDefaultSharedPreferences(requireContext())
            .getBoolean(PreferencesHelper.SCHEDULE_EXECUTION_CONFIRMATION, true)
        if (confirmExecution) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.schedule_execute_title)
                .setMessage(
                    String.format(
                        getString(R.string.schedule_execute_message),
                        sdf.format(transaction.transaction.nextPayDate),
                        transaction.currency?.amountToText(transaction.transaction.amount)
                    )
                )
                .setNegativeButton(R.string.dialog_no, null)
                .setPositiveButton(R.string.schedule_execute) { _: DialogInterface?, _: Int ->
                    mViewModel.execute(transaction)
                }
                .show()
        } else {
            mViewModel.execute(transaction)
        }
    }

    private fun editAndExecute(transaction: ScheduledTransactionDetails) {
        val transactionIntent =
            TransactionActivity.newScheduleExecuteIntent(
                requireContext(),
                transaction.transaction.id
            )
        startActivity(transactionIntent)
    }

    private fun skip(transaction: ScheduledTransactionDetails) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.schedule_skip_title)
            .setMessage(
                String.format(
                    getString(R.string.schedule_skip_message),
                    sdf.format(transaction.transaction.nextPayDate),
                    transaction.currency?.amountToText(transaction.transaction.amount)
                )
            )
            .setNegativeButton(R.string.dialog_no, null)
            .setPositiveButton(R.string.schedule_skip) { _: DialogInterface?, _: Int ->
                mViewModel.skip(transaction)
            }
            .show()
    }

    private fun postpone(transaction: ScheduledTransactionDetails) {
        val dialog = SchedulePostponeDialogFragment.newInstance(transaction.transaction.nextPayDate)
        dialog.setListener { date ->
            if (date.before(transaction.transaction.nextPayDate)) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.schedule_postpone_wrong_date_title)
                    .setMessage(R.string.schedule_postpone_wrong_date_message)
                    .show()
            } else {
                mViewModel.postpone(transaction, date)
            }
        }
        dialog.show(requireActivity().supportFragmentManager, "SchedulePostponeDialog")
    }

    private fun delete(transaction: ScheduledTransactionDetails) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.schedule_delete_title)
            .setMessage(
                String.format(
                    getString(R.string.schedule_delete_message),
                    sdf.format(transaction.transaction.nextPayDate),
                    transaction.currency?.amountToText(transaction.transaction.amount)
                )
            )
            .setNegativeButton(R.string.dialog_no, null)
            .setPositiveButton(R.string.budget_delete) { _: DialogInterface?, _: Int ->
                mViewModel.delete(transaction)
            }
            .show()
    }

    private fun duplicate(transaction: ScheduledTransactionDetails) {
        val scheduledTransactionIntent =
            TransactionActivity.newScheduledIntent(
                requireContext(),
                transaction.transaction.id,
                true
            )
        startActivity(scheduledTransactionIntent)
    }

    private fun showHistory(transaction: ScheduledTransactionDetails) =
        startActivity(
            ScheduledTransactionHistoryActivity.newIntent(
                requireContext(),
                transaction.transaction.id
            )
        )

    inner class ScheduleEditActivityContract : ActivityResultContract<UUID, String?>() {
        override fun createIntent(context: Context, input: UUID): Intent {
            return TransactionActivity.newScheduledIntent(context, input)
        }

        override fun parseResult(resultCode: Int, intent: Intent?): String? {
            return null
        }
    }

    companion object {
        fun newInstance(): ScheduledTransactionListFragment {
            val fragment = ScheduledTransactionListFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
