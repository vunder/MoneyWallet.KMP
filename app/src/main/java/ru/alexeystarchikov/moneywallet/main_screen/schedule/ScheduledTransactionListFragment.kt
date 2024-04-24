package ru.alexeystarchikov.moneywallet.main_screen.schedule

import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.activityViewModels
import androidx.preference.PreferenceManager
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.TransactionActivity
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation.ScheduleContentScreen
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.ScheduledTransactionHistoryActivity
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

@AndroidEntryPoint
class ScheduledTransactionListFragment : ComposableFragmentBase() {
    private lateinit var sdf: SimpleDateFormat
    private val mViewModel: ScheduledTransactionsViewModel by activityViewModels()

    @Composable
    override fun ComposableContent() {
        val schedules by mViewModel.scheduleGroups.collectAsState()

        ScheduleContentScreen(
            schedules = schedules,
            hasNoAccounts = mViewModel::hasNoAccounts,
            needAskScheduleExecution = mViewModel::needAskScheduleExecution,
            executeSchedule = mViewModel::execute,
            skipSchedule = mViewModel::skip,
            postponeSchedule = mViewModel::postpone,
            deleteSchedule = mViewModel::delete
        )
    }

//    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
//        super.onViewCreated(view, savedInstanceState)
//
//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.STARTED) {
//                launch {
//                    mViewModel.mainCurrency
//                        .filter { _binding != null }
//                        .collect { mainCurrency ->
//                            val preserveDecimals =
//                                PreferencesHelper.getPreserveDecimals(requireContext())
//                            mainCurrency.setPreserveDecimals(preserveDecimals)
//                            mAdapter = ScheduledTransactionAdapter(
//                                mainCurrency,
//                                PreferencesHelper.getTransactionDateFormat(requireContext()),
//                                { id -> contract.launch(id) },
//                                { details ->
//                                    requireActivity().supportFragmentManager.let {
//                                        ScheduledTransactionMenuBottomSheetFragment.newInstance(
//                                            details
//                                        )
//                                            .apply {
//                                                onEdit = ::edit
//                                                onExecute = ::execute
//                                                onEditAndExecute = ::editAndExecute
//                                                onSkip = ::skip
//                                                onPostpone = ::postpone
//                                                onDelete = ::delete
//                                                onDuplicate = ::duplicate
//                                                onShowHistory = ::showHistory
//                                                show(it, tag)
//                                            }
//                                    }
//                                }
//                            )
//                        }
//                }
//            }
//        }
//    }


    companion object {
        fun newInstance(): ScheduledTransactionListFragment {
            val fragment = ScheduledTransactionListFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
