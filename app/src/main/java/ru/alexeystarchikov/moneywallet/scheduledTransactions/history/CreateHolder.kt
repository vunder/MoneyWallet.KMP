package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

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
        val once = schedule.schedule.type === ScheduleType.Once
        binding.scheduleIcon.setImageResource(
            if (once) R.drawable.ic_insert_invitation_black_24dp else R.drawable.ic_repeat_black_24dp
        )

        if (schedule.otherTransaction == null) {
            binding.scheduleCategory.text = itemView.context.getString(
                if (schedule.schedule.amount < BigDecimal.ZERO) R.string.transfer_dest else R.string.transfer_source,
                schedule.otherAccount?.name ?: "???"
            )
        } else {
            binding.scheduleCategory.text = schedule.category?.fullName
        }
        binding.scheduleReceiver.text = schedule.receiver?.name
        binding.scheduleProject.text = schedule.project?.fullName

        binding.processingDate.text = formatDateTime(schedule.schedule.processingDate!!)
        binding.scheduleAmount.text = schedule.currency.amountToText(schedule.schedule.amount)
        binding.scheduleMemo.text = MemoTemplatesHelper.processTemplates(
            itemView.context,
            schedule.schedule.memo,
            schedule.schedule.nextPayDate
        )
        binding.scheduleAccount.text = schedule.account.name
    }
}
