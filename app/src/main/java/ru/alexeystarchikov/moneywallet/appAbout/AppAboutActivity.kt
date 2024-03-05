package ru.alexeystarchikov.moneywallet.appAbout

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.application.AppTracer
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import javax.inject.Inject

@AndroidEntryPoint
class AppAboutActivity : ComposableActivityBase() {
    @Inject
    lateinit var tracer: AppTracer

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    private var _billingHelper: BillingHelper? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tracer.event("AppAbout", mapOf("mode" to "activity"))
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        _billingHelper?.onNewIntent(intent)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        _billingHelper?.onActivityResult(requestCode, data)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun ScreenContent() {
        val viewModel = hiltViewModel<AppAboutViewModel>()
        val localContext = LocalContext.current

        LaunchedEffect(true) {
            preferenceAccessor.proVersionStatus.let { status ->
                if (status == PurchaseStatus.Unknown)
                    createBillingClient(false) { viewModel.setPurchased(it) }
                else
                    viewModel.setPurchased(status == PurchaseStatus.Purchased)
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 20 / 255f),
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = { Text(text = stringResource(id = R.string.app_name)) },
                    navigationIcon = {
                        IconButton(onClick = { onBackPressedDispatcher.onBackPressed() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                )
            }
        ) { innerPaddings ->
            AppAboutContent(
                modifier = Modifier.padding(innerPaddings),
                onRequestPurchase = { createBillingClient(true, it) },
                onRestorePurchase = { createBillingClient(false, it) }
            )
        }
    }

    private fun createBillingClient(purchase: Boolean, onPurchaseStatus: (Boolean) -> Unit) {
        _billingHelper = BillingHelper(this).apply {
            setOnPurchaseListener {
                PreferencesHelper.fulfillProVersion(this@AppAboutActivity, it)
                onPurchaseStatus(it)
                _billingHelper = null
            }
            if (purchase)
                purchaseProVersion()
            else
                checkPurchase()
        }
    }

    companion object {
        fun newIntent(packageContext: Context?): Intent {
            return Intent(packageContext, AppAboutActivity::class.java)
        }
    }
}
