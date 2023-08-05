package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import com.lriccardo.timelineview.TimelineAdapter
import com.lriccardo.timelineview.TimelineView
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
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
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory

class HistoryAdapter
    : ListAdapter<ScheduleHistoryDetails, HolderBase>(callback), TimelineAdapter {
    companion object {
        val callback = object : DiffUtil.ItemCallback<ScheduleHistoryDetails>() {
            override fun areItemsTheSame(
                oldItem: ScheduleHistoryDetails,
                newItem: ScheduleHistoryDetails
            ) =
                oldItem.schedule.id == newItem.schedule.id

            override fun areContentsTheSame(
                oldItem: ScheduleHistoryDetails,
                newItem: ScheduleHistoryDetails
            ) =
                oldItem.schedule == newItem.schedule
        }
    }

    override fun getItemViewType(position: Int): Int =
        getItem(position).schedule.editMode.ordinal

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HolderBase =
        when (ScheduleEditHistory.values()[viewType]) {
            ScheduleEditHistory.Create -> CreateHolder(
                ListItemScheduledTransactionHistoryCreateBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            ScheduleEditHistory.Edit -> EditHolder(
                ListItemScheduledTransactionHistoryEditBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            ScheduleEditHistory.Delete -> DeleteHolder(
                ListItemScheduledTransactionHistoryDeleteBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            ScheduleEditHistory.Skip -> SkipHolder(
                ListItemScheduledTransactionHistorySkipBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            ScheduleEditHistory.Postpone -> PostponeHolder(
                ListItemScheduledTransactionHistoryPostponeBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            ScheduleEditHistory.Execute -> ExecuteHolder(
                ListItemScheduledTransactionHistoryExecuteBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            ScheduleEditHistory.EditAndExecute -> EditAndExecuteHolder(
                ListItemScheduledTransactionHistoryEditAndExecuteBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            ScheduleEditHistory.NothingToExecute -> NothingToExecuteHolder(
                ListItemScheduledTransactionHistoryNothingToExecuteBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            ScheduleEditHistory.ExecuteAutomatically -> ExecuteAutomaticallyHolder(
                ListItemScheduledTransactionHistoryExecuteAutomaticallyBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            ScheduleEditHistory.NothingToExecuteAutomatically -> NothingToExecuteAutomaticallyHolder(
                ListItemScheduledTransactionHistoryNothingToExecuteAutomaticallyBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )
        }

    override fun onBindViewHolder(holder: HolderBase, position: Int) =
        holder.bind(
            getItem(position),
            // Because history is in descent mode - previous item in the next one
            if (position < (itemCount - 1)) getItem(position + 1) else null
        )

    override fun getLineStyle(position: Int): TimelineView.LineStyle {
        val item = getItem(position)
        return when (item.schedule.editMode) {
            ScheduleEditHistory.Skip,
            ScheduleEditHistory.Postpone,
            ScheduleEditHistory.NothingToExecute,
            ScheduleEditHistory.NothingToExecuteAutomatically ->
                TimelineView.LineStyle.Dashed

            else -> TimelineView.LineStyle.Normal
        }
    }

    override fun getIndicatorStyle(position: Int): TimelineView.IndicatorStyle {
        val item = getItem(position)
        return when (item.schedule.editMode) {
            ScheduleEditHistory.Execute,
            ScheduleEditHistory.EditAndExecute,
            ScheduleEditHistory.ExecuteAutomatically ->
                TimelineView.IndicatorStyle.Filled

            ScheduleEditHistory.Create,
            ScheduleEditHistory.Delete,
            ScheduleEditHistory.NothingToExecute,
            ScheduleEditHistory.NothingToExecuteAutomatically ->
                TimelineView.IndicatorStyle.Empty

            ScheduleEditHistory.Edit,
            ScheduleEditHistory.Skip,
            ScheduleEditHistory.Postpone ->
                TimelineView.IndicatorStyle.Checked
        }
    }
}
