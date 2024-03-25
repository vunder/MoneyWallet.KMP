package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation.ScheduledTransactionsHistoryScreen
import java.util.UUID

@AndroidEntryPoint
class ScheduledTransactionHistoryActivity : ComposableActivityBase() {
    @Composable
    override fun ScreenContent() {
        ScheduledTransactionsHistoryScreen(
            scheduleId = intent?.extras?.getUUID(EXTRA_SCHEDULE_ID) ?: emptyGuid(),
            onBack = { onBackPressedDispatcher.onBackPressed() }
        )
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
