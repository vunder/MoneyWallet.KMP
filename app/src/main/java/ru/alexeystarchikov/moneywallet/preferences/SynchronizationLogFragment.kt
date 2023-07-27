package ru.alexeystarchikov.moneywallet.preferences

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mimetis.dotmim.sync.SyncResult
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.ListItemSyncWorklogBinding
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import java.text.DateFormat
import java.util.UUID
import kotlin.math.abs

@AndroidEntryPoint
class SynchronizationLogFragment : Fragment(R.layout.fragment_sync_log) {
    private val viewModel: SynchronizationLogViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val workAdapter = Adapter { id ->
            lifecycleScope.launch {
                val syncResult = viewModel.getSyncResult(id)
                if (syncResult.isNotBlank())
                    Toast.makeText(
                        requireContext(),
                        syncResult,
                        Toast.LENGTH_SHORT
                    ).show()
            }
        }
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

    private class WorkHolder(
        private val binding: ListItemSyncWorklogBinding,
        private val clickHandler: (UUID) -> Unit
    ) :
        RecyclerView.ViewHolder(binding.root) {
        private val formatter =
            DateFormat.getDateTimeInstance()//(DateFormat.LONG, Locale.getDefault())
        private var id = emptyGuid()

        fun bind(data: Work) {
            id = data.id
            binding.startDate.text = formatter.format(data.startDate)
            if (data.finishDate != null) {
                val duration = getVConfDuration(data.startDate.time, data.finishDate!!.time)
                binding.duration.text = duration
            }
            binding.launchType.text = data.type.name
            binding.statusIcon.setImageResource(
                when (data.status) {
                    Status.Success -> R.drawable.baseline_check_24
                    Status.Failure -> R.drawable.baseline_cancel_24
                    else -> 0
                }
            )
        }

        fun getVConfDuration(startTime: Long, endTime: Long): String {
            val duration = abs(endTime - startTime)
            if (duration <= 0) {
                return "00:00:00"
            } /*from ww w.j a v  a2 s  .  co  m*/
            val h = duration / 60 / 60 / 1000
            val moH = duration % (60 * 60 * 1000)
            val m = moH / 60 / 1000
            val moM = moH % (60 * 1000)
            val s = moM / 1000
            val sb = StringBuffer(20)
            if (h < 10) {
                sb.append(0)
            }
            sb.append(h)
            sb.append(":")
            if (m < 10) {
                sb.append(0)
            }
            sb.append(m)
            sb.append(":")
            if (s < 10) {
                sb.append(0)
            }
            sb.append(s)
            return sb.toString()
        }

        init {
            itemView.setOnClickListener { clickHandler.invoke(id) }
        }
    }

    private class Adapter(
        private val clickHandler: (UUID) -> Unit
    ) : PagingDataAdapter<Work, WorkHolder>(callback) {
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
                ),
                clickHandler
            )

        override fun onBindViewHolder(holder: WorkHolder, position: Int) {
            getItem(position)?.let { holder.bind(it) }
        }
    }
}
