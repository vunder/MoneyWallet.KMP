package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.application.AccountProjectionViewModel
import ru.alexeystarchikov.moneywallet.accounts.presentation.ProjectionContent
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import java.util.UUID

@AndroidEntryPoint
class AccountProjectionActivity : ComposableActivityBase() {
    private val viewModel by viewModels<AccountProjectionViewModel>()

    override fun onSettingContent(savedInstanceState: Bundle?) {
        super.onSettingContent(savedInstanceState)

        val accountId = intent?.extras?.getUUID(EXTRA_ACCOUNT_ID) ?: emptyGuid()
        viewModel.setAccountId(accountId)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun ScreenContent() {
        Scaffold(
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = {
                        val accountName by viewModel.accountName.collectAsState()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = stringResource(id = R.string.account_details_projection))
                            Icon(
                                Icons.Default.KeyboardDoubleArrowRight,
                                null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            Text(text = accountName)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { onBackPressedDispatcher.onBackPressed() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                )
            }
        ) { contentPadding ->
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
