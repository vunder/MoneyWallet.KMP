package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import java.util.UUID

@AndroidEntryPoint
class ScheduledTransactionHistoryActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment = ScheduledTransactionHistoryFragment()

    companion object {
        val EXTRA_SCHEDULE_ID =
            ScheduledTransactionHistoryActivity::class.java.name + ".SCHEDULE_ID"

        fun newIntent(context: Context, scheduleId: UUID): Intent =
            Intent(context, ScheduledTransactionHistoryActivity::class.java).apply {
                putUUID(EXTRA_SCHEDULE_ID, scheduleId)
            }
    }
}