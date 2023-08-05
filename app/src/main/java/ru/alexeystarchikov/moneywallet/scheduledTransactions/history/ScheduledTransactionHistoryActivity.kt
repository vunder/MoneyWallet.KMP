package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import java.util.UUID

@AndroidEntryPoint
class ScheduledTransactionHistoryActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment = ScheduledTransactionHistoryFragment().apply {
        arguments = Bundle().apply {
            putUUID(EXTRA_SCHEDULE_ID, intent?.extras?.getUUID(EXTRA_SCHEDULE_ID) ?: emptyGuid())
        }
    }

    companion object {
        val EXTRA_SCHEDULE_ID =
            ScheduledTransactionHistoryActivity::class.java.name + ".SCHEDULE_ID"

        fun newIntent(context: Context, scheduleId: UUID): Intent =
            Intent(context, ScheduledTransactionHistoryActivity::class.java).apply {
                putUUID(EXTRA_SCHEDULE_ID, scheduleId)
            }
    }
}
