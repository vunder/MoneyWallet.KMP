package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryCreateBinding
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.ScheduleType

class CreateHolder(
    private val binding: ListItemScheduledTransactionHistoryCreateBinding
) : HolderBase(binding.root) {
    override fun bind(
        schedule: HistoryScheduledTransaction,
        prevSchedule: HistoryScheduledTransaction?
    ) {
        val once = schedule.type === ScheduleType.Once
        binding.scheduleIcon.setImageResource(
            if (once) R.drawable.ic_insert_invitation_black_24dp else R.drawable.ic_repeat_black_24dp
        )

        binding.scheduleCategory.text = schedule.categoryId?.toString()
        binding.scheduleReceiver.text = schedule.receiverId?.toString()
        binding.scheduleProject.text = schedule.projectId?.toString()

        binding.processingDate.text = dateFormatter.format(schedule.processingDate!!)
        binding.scheduleAmount.text = schedule.amount.toString()
        binding.scheduleMemo.text = MemoTemplatesHelper.processTemplates(
            itemView.context,
            schedule.memo,
            schedule.nextPayDate
        )
        binding.scheduleAccount.text = schedule.accountId.toString()
    }
}
