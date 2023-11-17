package ru.alexeystarchikov.moneywallet.preferences

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.ListItemSyncWorklogBinding
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.text.DateFormat
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date
import java.util.UUID
import kotlin.math.abs

@AndroidEntryPoint
class SynchronizationLogFragment : ComposableFragmentBase() {
    private val viewModel: SynchronizationLogViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val workAdapter = Adapter { id ->
            lifecycleScope.launch {
                val syncResult = viewModel.getSyncResult(id)
                if (syncResult.isNotBlank())
                    Snackbar.make(
                        view,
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

    @Composable
    override fun ComposableContent() {

    }

    @Composable
    fun LogItem(data: Work, dateFormatProvider: (Date) -> String, onClick: (UUID) -> Unit) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp)
                .clickable { onClick(data.id) }
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = dateFormatProvider(data.startDate))
                if (data.finishDate != null) {
                    val duration = getVConfDuration(data.startDate.time, data.finishDate!!.time)
                    Text(text = duration)
                }
                Text(text = data.type.name)
            }

            Icon(
                modifier = Modifier
                    .fillMaxHeight()
                    .align(Alignment.CenterVertically),
                imageVector = when (data.status) {
                    Status.Success -> Icons.Default.Check
                    Status.Failure -> Icons.Default.Clear
                    else -> Icons.Outlined.Info
                },
                contentDescription = null,
                tint = when (data.status) {
                    Status.Success -> customColors.amountPositiveColor
                    Status.Failure -> MaterialTheme.colorScheme.error
                    else -> customColors.todayColor
                }
            )
        }
    }

    @Preview(heightDp = 80)
    @Composable
    fun PreviewLogItem() {
        AppTheme {
            LogItem(
                data = Work(
                    startDate = Date.from(
                        LocalDateTime.now().minusSeconds(17).atZone(ZoneId.systemDefault())
                            .toInstant()
                    ),
                    finishDate = Date.from(
                        LocalDateTime.now().atZone(ZoneId.systemDefault()).toInstant()
                    ),
                    type = LaunchType.Manual,
                    status = Status.Unknown
                ),
                dateFormatProvider = DateFormat.getDateTimeInstance()::format,
                onClick = {}
            )
        }
    }

    private fun getVConfDuration(startTime: Long, endTime: Long): String {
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
