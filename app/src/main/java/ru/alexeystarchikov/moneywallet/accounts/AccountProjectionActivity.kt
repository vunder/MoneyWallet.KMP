package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.accounts.application.AccountProjectionViewModel
import ru.alexeystarchikov.moneywallet.accounts.presentation.ProjectionContent
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import java.util.UUID

@AndroidEntryPoint
class AccountProjectionActivity : ComposableActivityBase() {
    private val viewModel by viewModels<AccountProjectionViewModel>()

    override fun onSettingContent(savedInstanceState: Bundle?) {
        super.onSettingContent(savedInstanceState)

        val accountId = intent?.extras?.getUUID(EXTRA_ACCOUNT_ID) ?: emptyGuid()
        viewModel.setAccountId(accountId)
    }

    @Composable
    override fun ScreenContent() {
        Scaffold { contentPadding ->
            val monthsCount by viewModel.monthsCount.collectAsState()
            val factor = remember(monthsCount) {
                if (monthsCount < 12) (monthsCount - 1).toFloat() else (monthsCount / 12.0f) + 10
            }
            val projection by viewModel.projection.collectAsState()

            ProjectionContent(
                modifier = Modifier.padding(contentPadding),
                factor = factor,
                onFactorChanged = viewModel::setFactor,
                projection = projection
            )
        }
    }

    companion object {
        val EXTRA_ACCOUNT_ID = AccountProjectionActivity::class.java.name + ".ACCOUNT_ID"

        fun newIntent(packageContext: Context, accountId: UUID): Intent =
            Intent(packageContext, AccountProjectionActivity::class.java).apply {
                putUUID(EXTRA_ACCOUNT_ID, accountId)
            }
    }
}
