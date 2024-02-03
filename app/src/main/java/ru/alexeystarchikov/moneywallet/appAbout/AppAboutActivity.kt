package ru.alexeystarchikov.moneywallet.appAbout

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.util.Locale

@AndroidEntryPoint
class AppAboutActivity : ComposableActivityBase() {
    private var _billingHelper: BillingHelper? = null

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

    @Composable
    override fun ScreenContent() {
        val viewModel = hiltViewModel<AppAboutViewModel>()
        val localContext = LocalContext.current

        LaunchedEffect(true) {
            PreferencesHelper.proVersionStatus(localContext).let { status ->
                if (status == PreferencesHelper.PurchaseStatus.Unknown)
                    createBillingClient(false) { viewModel.setPurchased(it) }
                else
                    viewModel.setPurchased(status == PreferencesHelper.PurchaseStatus.Purchased)
            }
        }

        Content(
            onSendEmailClick = { sendEmailClick() },
            onPurchasesClick = { createBillingClient(true) { viewModel.setPurchased(it) } },
            onRestorePurchasesClick = { createBillingClient(false) { viewModel.setPurchased(it) } }
        )
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @Composable
    fun Content(
        onSendEmailClick: () -> Unit,
        onPurchasesClick: () -> Unit,
        onRestorePurchasesClick: () -> Unit
    ) {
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
            },
            floatingActionButton = {
                FloatingActionButton(onClick = onSendEmailClick) {
                    Icon(Icons.Filled.Email, "")
                }
            }
        ) { innerPaddings ->
            Box(
                modifier = Modifier
                    .padding(innerPaddings)
                    .fillMaxSize()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            modifier = Modifier
                                .size(120.dp)
                                .padding(8.dp),
                            painter = painterResource(R.drawable.ic_icon),
                            contentDescription = null
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        )
                        {
                            Text(
                                modifier = Modifier.padding(top = 9.dp),
                                text = stringResource(R.string.prefs_about_version)
                            )
                            Text(
                                fontSize = 18.sp,
                                text = stringResource(R.string.full_version)
                            )
                            Text(
                                modifier = Modifier.padding(top = 8.dp),
                                fontSize = 12.sp,
//                        fontWeight = FontWeight.Thin,
                                fontFamily = FontFamily.Monospace,
                                text = stringResource(R.string.app_copyright)
                            )
                            Text(
                                modifier = Modifier.padding(top = 8.dp),
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = customColors.colorAccent,
                                text = stringResource(R.string.about_author)
                            )
                        }
                    }

                    // Purchase status
                    val viewModel = hiltViewModel<AppAboutViewModel>()
                    val purchasedStatus by viewModel.purchaseState.collectAsStateWithLifecycle()
                    PurchaseStatus(
                        modifier = Modifier.padding(top = 8.dp, start = 8.dp),
                        status = purchasedStatus,
                        onClick = onPurchasesClick
                    )

                    // Icons
                    Row(
                        modifier = Modifier.padding(top = 8.dp, start = 8.dp)
                    ) {
                        Text(stringResource(R.string.about_icons_by))
                        Text(
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .clickable { iconsAuthorClick() },
                            fontWeight = FontWeight.Bold,
                            text = stringResource(R.string.about_icons_author)
                        )
                    }

                    // Links
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        val fbVisible =
                            remember { Locale.getDefault().language != "ru" && Locale.getDefault().country != "ru" }
                        if (fbVisible)
                            Image(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clickable { fbClick() }
                                    .padding(end = 8.dp),
                                painter = painterResource(R.drawable.social_fb),
                                contentDescription = null
                            )
                        Image(
                            modifier = Modifier
                                .size(80.dp)
                                .clickable { vkClick() }
                                .padding(end = 8.dp),
                            painter = painterResource(R.drawable.social_vk),
                            contentDescription = null
                        )
                    }
                }

                Button(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 16.dp),
                    onClick = onRestorePurchasesClick
                ) {
                    Text(stringResource(R.string.prefs_about_restore_purchases))
                }
            }
        }
    }

    @Composable
    fun PurchaseStatus(
        modifier: Modifier = Modifier,
        status: PreferencesHelper.PurchaseStatus,
        onClick: () -> Unit
    ) {
        Row(
            modifier = modifier
        ) {
            Text(stringResource(R.string.prefs_about_purchase_caption))
            val textColor = if (status == PreferencesHelper.PurchaseStatus.Purchased)
                MaterialTheme.colorScheme.onSurface
            else
                MaterialTheme.colorScheme.primary
            Text(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .clickable(
                        enabled = status != PreferencesHelper.PurchaseStatus.Purchased,
                        onClick = onClick
                    ),
                color = textColor,
                text = when (status) {
                    PreferencesHelper.PurchaseStatus.Unknown -> "N/A"
                    PreferencesHelper.PurchaseStatus.Purchased -> stringResource(R.string.prefs_about_purchase_status_true)
                    PreferencesHelper.PurchaseStatus.NotPurchased -> stringResource(R.string.prefs_about_purchase_status_false)
                }
            )
        }
    }

    private fun iconsAuthorClick() {
//        val browserIntent =
//            Intent(Intent.ACTION_VIEW, Uri.parse("mailto:spider3220@outlook.com"))
//        startActivity(browserIntent)
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf("spider3220@outlook.com"))
        }
        startActivity(Intent.createChooser(emailIntent, "Send email..."))
    }

    private fun vkClick() {
        val browserIntent =
            Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.prefs_app_web_site_vk)))
        startActivity(browserIntent)
    }

    private fun fbClick() {
        val browserIntent =
            Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.prefs_app_web_site_fb)))
        startActivity(browserIntent)
    }

    private fun sendEmailClick() {
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            val subject = String.format("#MoneyWallet %s support request", BuildConfig.VERSION_NAME)
            val body = buildString(500) {
                append("App ").appendLine(BuildConfig.VERSION_NAME)
                append("Android ").append(Build.VERSION.RELEASE).append(" SDK")
                    .appendLine(Build.VERSION.SDK_INT)
                appendLine("${Build.MANUFACTURER}, ${Build.MODEL} Platform ${BuildConfig.FLAVOR} ")
                append("Flavor=").appendLine(BuildConfig.FLAVOR)
                appendLine(if (PreferencesHelper.isProVersion(this@AppAboutActivity)) "Pro" else "(NoPro)")
                append("DB_VERSION=").appendLine(DB_VERSION)
//                database.openHelper.readableDatabase.query("SELECT Date, VersionMajor, VersionMinor, AndroidVersion  FROM Version ORDER BY VersionMajor DESC, VersionMinor DESC, AndroidVersion DESC")
//                    .use { cursor ->
//                        if (cursor.moveToNext()) {
//                                append("Last DB update: ")
//                                append("Date=").append(cursor.getString(0)).append(", ")
//                                append("VersionMajor=").append(cursor.getInt(1)).append(", ")
//                                append("VersionMinor=").append(cursor.getInt(2)).append(", ")
//                                append("AndroidVersion=").appendLine(cursor.getInt(3))
//                        }
//                    }
            }

            data = Uri.parse("mailto:")

            putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        startActivity(Intent.createChooser(emailIntent, "Send email..."))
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
