package ru.alexeystarchikov.moneywallet.preferences

import android.os.Bundle
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.ListItemSyncWorklogBinding
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import java.util.Locale
import java.util.zip.Inflater

@AndroidEntryPoint
class SynchronizationLogFragment : Fragment(R.layout.fragment_sync_log) {
    private val viewModel: SynchronizationLogViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val workAdapter = Adapter()
        view.findViewById<RecyclerView>(R.id.sync_log).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = workAdapter
        }
        lifecycleScope.launch {
            viewModel.log.collect {
                workAdapter.submitData(it)
            }
        }
    }

    private class WorkHolder(private val binding: ListItemSyncWorklogBinding) :
        RecyclerView.ViewHolder(binding.root) {
        private val formatter = DateFormat.getDateTimeInstance()//(DateFormat.LONG, Locale.getDefault())

        fun bind(data: Work) {
            binding.startDate.text = formatter.format(data.startDate)
            if (data.finishDate != null) {
                binding.duration.text = DateUtils.getRelativeTimeSpanString(
                    data.startDate.time,
                    data.finishDate!!.time,
                    DateUtils.SECOND_IN_MILLIS,
                    DateUtils.FORMAT_ABBREV_ALL
                ).toString()
            }
            binding.launchType.text = data.type.name
            binding.status.text = data.status.name
        }
    }

    private class Adapter : PagingDataAdapter<Work, WorkHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<Work>() {
                override fun areItemsTheSame(oldItem: Work, newItem: Work) =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(oldItem: Work, newItem: Work) =
                    oldItem == newItem
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkHolder =
            WorkHolder(
                ListItemSyncWorklogBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

        override fun onBindViewHolder(holder: WorkHolder, position: Int) {
            getItem(position)?.let { holder.bind(it) }
        }
    }
}
