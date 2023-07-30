package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.lriccardo.timelineview.TimelineAdapter
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.databinding.FragmentScheduledTransactionHistoryBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryBinding
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction

@AndroidEntryPoint
class ScheduledTransactionHistoryFragment : FragmentBase() {
    private var _binding: FragmentScheduledTransactionHistoryBinding? = null
    private val binding get() = _binding!!
    private val adapter = Adapter()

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
        binding.history.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this.adapter
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lifecycleScope.launch {
            viewModel.history.collect { adapter.submitList(it) }
        }
    }

    private class Adapter :
        ListAdapter<HistoryScheduledTransaction, Holder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<HistoryScheduledTransaction>() {
                override fun areItemsTheSame(
                    oldItem: HistoryScheduledTransaction,
                    newItem: HistoryScheduledTransaction
                ) =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(
                    oldItem: HistoryScheduledTransaction,
                    newItem: HistoryScheduledTransaction
                ) =
                    oldItem == newItem
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(
                ListItemScheduledTransactionHistoryBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

        override fun onBindViewHolder(holder: Holder, position: Int) =
            holder.bind(getItem(position))
    }

    private class Holder(private val binding: ListItemScheduledTransactionHistoryBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(data: HistoryScheduledTransaction) {
            binding.date.text = data.processingDate?.toString()
        }
    }
}