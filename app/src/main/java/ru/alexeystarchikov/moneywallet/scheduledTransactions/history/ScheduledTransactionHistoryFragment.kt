package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import com.lriccardo.timelineview.TimelineAdapter
import com.lriccardo.timelineview.TimelineDecorator
import com.lriccardo.timelineview.TimelineView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.databinding.FragmentScheduledTransactionHistoryBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryCreateBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryDeleteBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryEditAndExecuteBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryEditBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryExecuteAutomaticallyBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryExecuteBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryNothingToExecuteAutomaticallyBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryNothingToExecuteBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryPostponeBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistorySkipBinding
import ru.alexeystarchikov.moneywallet.helpers.getResourceColor
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory

@AndroidEntryPoint
class ScheduledTransactionHistoryFragment : FragmentBase() {
    private var _binding: FragmentScheduledTransactionHistoryBinding? = null
    private val binding get() = _binding!!
    private val adapter = HistoryAdapter()

    private val viewModel: ScheduledTransactionHistoryViewModel by activityViewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scheduleId =
            requireArguments().getUUID(ScheduledTransactionHistoryActivity.EXTRA_SCHEDULE_ID)
        viewModel.setScheduleId(scheduleId)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScheduledTransactionHistoryBinding.inflate(inflater, container, false)
        binding.history.let {
            it.layoutManager = LinearLayoutManager(requireContext())
            it.adapter = adapter
            it.addItemDecoration(
                TimelineDecorator(
                    position = TimelineDecorator.Position.Left,
                    indicatorColor = requireContext().getResourceColor(android.R.attr.colorPrimary),
                    lineColor = requireContext().getResourceColor(android.R.attr.colorPrimary),
//                    indicatorSize = 18f,
//                    lineWidth = 10f
                )
            )
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launch {
            viewModel.history.collect { adapter.submitList(it) }
        }
    }
}
