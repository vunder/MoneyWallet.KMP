package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import android.view.View
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryCreateBinding
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import java.math.BigDecimal

class CreateHolder(
    private val binding: ListItemScheduledTransactionHistoryCreateBinding
) : HolderBase(binding.root) {
    override fun bind(
        schedule: ScheduleHistoryDetails,
        prevSchedule: ScheduleHistoryDetails?
    ) {
        binding.processingDate.text = formatDateTime(schedule.schedule.processingDate!!)
        binding.nextDate.text = formatDate(schedule.schedule.nextPayDate)

        val once = schedule.schedule.type === ScheduleType.Once
        binding.scheduleIcon.setImageResource(
            if (once) R.drawable.ic_insert_invitation_black_24dp else R.drawable.ic_repeat_black_24dp
        )

        if (schedule.otherTransaction == null) {
            binding.scheduleCategory.text = schedule.category?.fullName
            binding.scheduleCategory.visibility = if (schedule.category != null) View.VISIBLE else View.GONE
        } else {
            binding.scheduleCategory.text = itemView.context.getString(
                if (schedule.schedule.amount < BigDecimal.ZERO) R.string.transfer_dest else R.string.transfer_source,
                schedule.otherAccount?.name ?: "???"
            )
            binding.scheduleCategory.visibility = View.VISIBLE
        }
        binding.scheduleReceiver.text = schedule.receiver?.name
        binding.scheduleReceiver.visibility = if (schedule.receiver != null) View.VISIBLE else View.GONE
        binding.scheduleProject.text = schedule.project?.fullName
        binding.scheduleProject.visibility = if (schedule.project != null) View.VISIBLE else View.GONE

        binding.scheduleAmount.text = schedule.currency.amountToText(schedule.schedule.amount)
        binding.scheduleMemo.text = MemoTemplatesHelper.processTemplates(
            itemView.context,
            schedule.schedule.memo,
            schedule.schedule.nextPayDate
        )
        binding.scheduleAccount.text = schedule.account.name
    }
}
