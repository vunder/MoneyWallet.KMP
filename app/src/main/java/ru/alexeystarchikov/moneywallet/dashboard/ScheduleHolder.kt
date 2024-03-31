package ru.alexeystarchikov.moneywallet.dashboard

import android.view.View
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemDashboardScheduleBinding
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class ScheduleHolder(
    dateFormat: String,
    contextMenuListener: (ScheduledTransactionDetails) -> Unit,
    clickHandler: (UUID) -> Unit,
    private val mBinding: ListItemDashboardScheduleBinding
) : RecyclerView.ViewHolder(mBinding.root) {
    private lateinit var transaction: ScheduledTransactionDetails
    private val mDateFormat: SimpleDateFormat =
        SimpleDateFormat(dateFormat, Locale.getDefault())

    fun bind(item: ScheduledTransactionDetails) {
        transaction = item

        val calendar = Calendar.getInstance(Locale.getDefault()).apply {
            time = transaction.transaction.nextPayDate
            resetTime()
        }
        val todayCalendar = Calendar.getInstance(Locale.getDefault()).apply { resetTime() }

        mBinding.highlight.setBackgroundColor(
            ContextCompat.getColor(
                itemView.context,
                if (calendar < todayCalendar)
                    R.color.amountNegative
                else if (calendar == todayCalendar)
                    R.color.today
                else {
                    val c = Calendar.getInstance(Locale.getDefault()).apply {
                        time = transaction.transaction.nextPayDate
                        resetTime()
                        add(Calendar.DATE, 2)
                    }
                    if (calendar <= c)
                        R.color.amountPositive
                    else
                        R.color.transparent
                }
            )
        )

        val days = TimeUnit.DAYS.convert(
            calendar.timeInMillis - todayCalendar.timeInMillis + 1,
            TimeUnit.MILLISECONDS
        ).toInt()
        mBinding.highlight.text = when {
            days < -2 ->
                // %d days expired
                itemView.context.getString(R.string.notifications_schedule_reminder_days_ago, abs(days))
            days == -2 ->
                itemView.context.getString(R.string.notifications_schedule_reminder_day_before_yesterday)
            days == -1 ->
                itemView.context.getString(R.string.notifications_schedule_reminder_yesterday)
            days == 0 ->
                itemView.context.getString(R.string.notifications_schedule_reminder_today)
            days == 1 ->
                itemView.context.getString(R.string.notifications_schedule_reminder_tomorrow)
            days == 2 ->
                itemView.context.getString(R.string.notifications_schedule_reminder_day_after_tomorrow)
            else ->
                itemView.context.getString(R.string.notifications_schedule_reminder_days_later, days)
        }

        val once = transaction.transaction.type === ScheduleType.Once
        mBinding.scheduleIcon.setImageResource(if (once) R.drawable.ic_insert_invitation_black_24dp else R.drawable.ic_repeat_black_24dp)
        val year = transaction.transaction.nextPayDate.getDateYear()
        if (year != DateTimeHelper.year) {
            mBinding.scheduleDateYear.text = year.toString()
            mBinding.scheduleDateYear.visibility = View.VISIBLE
        } else {
            mBinding.scheduleDateYear.visibility = View.GONE
        }
        mBinding.scheduleDate.text = mDateFormat.format(transaction.transaction.nextPayDate)
        mBinding.scheduleAmount.text =
            transaction.currency?.amountToText(transaction.transaction.amount)
        mBinding.scheduleAccount.text = transaction.account?.name
        if (transaction.otherTransaction != null) {
            // Transfer
            mBinding.scheduleAmount.setTextColor(
                ContextCompat.getColor(
                    itemView.context,
                    R.color.amountTransfer
                )
            )
            mBinding.scheduleReceiver.text = itemView.context.getString(
                R.string.schedule_transfer_dest,
                if (transaction.transaction.amount < BigDecimal.ZERO) transaction.otherAccount?.name else transaction.account?.name
            )
            mBinding.scheduleReceiver.visibility = View.VISIBLE
            mBinding.scheduleCategory.text = itemView.context.getString(
                R.string.schedule_transfer_source,
                if (transaction.transaction.amount < BigDecimal.ZERO) transaction.account?.name else transaction.otherAccount?.name
            )
            mBinding.scheduleCategory.visibility = View.VISIBLE
            if (transaction.project != null) {
                mBinding.scheduleProject.text = transaction.project?.fullName
                mBinding.scheduleProject.visibility = View.VISIBLE
            } else {
                mBinding.scheduleProject.visibility = View.GONE
            }
        } else {
            // Regular transaction
            mBinding.scheduleAmount.setTextColor(
                ContextCompat.getColor(
                    itemView.context,
                    if (transaction.transaction.amount <= BigDecimal.ZERO)
                        R.color.amountNegative
                    else
                        R.color.amountPositive
                )
            )
            if (transaction.receiver != null) {
                mBinding.scheduleReceiver.text = transaction.receiver?.name
                mBinding.scheduleReceiver.visibility = View.VISIBLE
            } else {
                mBinding.scheduleReceiver.visibility = View.GONE
            }
            when {
                transaction.category != null -> {
                    mBinding.scheduleCategory.text = transaction.category?.fullName
                    mBinding.scheduleCategory.visibility = View.VISIBLE
                }

                transaction.hasSplits -> {
                    mBinding.scheduleCategory.setText(R.string.has_splits_text)
                    mBinding.scheduleCategory.visibility = View.VISIBLE
                }

                else -> {
                    mBinding.scheduleCategory.visibility = View.GONE
                }
            }
            when {
                transaction.project != null -> {
                    mBinding.scheduleProject.text = transaction.project?.fullName
                    mBinding.scheduleProject.visibility = View.VISIBLE
                }

                transaction.hasSplits -> {
                    mBinding.scheduleProject.setText(R.string.has_splits_text)
                    mBinding.scheduleProject.visibility = View.VISIBLE
                }

                else -> {
                    mBinding.scheduleProject.visibility = View.GONE
                }
            }
        }
        var memo = transaction.transaction.memo?.trim { it <= ' ' }?.removeLineBreaks()
        if (!memo.isNullOrBlank()) {
            memo = MemoTemplatesHelper.processTemplates(
                itemView.context,
                memo,
                transaction.transaction.nextPayDate
            )
            mBinding.scheduleMemo.text = memo
            mBinding.scheduleMemo.visibility = View.VISIBLE
        } else {
            mBinding.scheduleMemo.visibility = View.GONE
        }
    }

    init {
        itemView.setOnClickListener { clickHandler(transaction.transaction.id) }
        itemView.setOnCreateContextMenuListener { _, _, _ -> contextMenuListener(transaction) }
    }
}
