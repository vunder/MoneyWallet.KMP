package ru.alexeystarchikov.moneywallet.appAbout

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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.helpers.AppAboutHelpers
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@Composable
fun AppAboutContent(
    modifier: Modifier = Modifier,
    onRequestPurchase: ((onPurchaseStatus: (Boolean) -> Unit) -> Unit)? = null,
    onRestorePurchase: ((onPurchaseStatus: (Boolean) -> Unit) -> Unit)? = null
) {
    val viewModel = hiltViewModel<AppAboutViewModel>()
    val localContext = LocalContext.current

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = {
                AppAboutHelpers.sendEmail(localContext, viewModel.isProVersion)
            }) {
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
                            text = BuildConfig.VERSION_NAME
                        )
                        Row {
                            Text(
                                style = MaterialTheme.typography.bodySmall,
                                text = "Build for: ${BuildConfig.FLAVOR}"
                            )
                        }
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
                val purchasedStatus by viewModel.purchaseState.collectAsStateWithLifecycle()
                PurchaseStatusComponent(
                    modifier = Modifier.padding(top = 8.dp, start = 8.dp),
                    status = purchasedStatus,
                    onClick = { onRequestPurchase?.invoke { viewModel.setPurchased(it) } }
                )

                // Icons
                Row(
                    modifier = Modifier.padding(top = 8.dp, start = 8.dp)
                ) {
                    Text(stringResource(R.string.about_icons_by))
                    Text(
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .clickable { AppAboutHelpers.iconAuthorEmail(localContext) },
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
                    val fbVisible = remember { !viewModel.isRussian }
                    if (fbVisible)
                        Image(
                            modifier = Modifier
                                .size(80.dp)
                                .padding(end = 8.dp)
                                .clickable { AppAboutHelpers.openFbPage(localContext) },
                            painter = painterResource(R.drawable.social_fb),
                            contentDescription = null
                        )
                    Image(
                        modifier = Modifier
                            .size(80.dp)
                            .padding(end = 8.dp)
                            .clickable { AppAboutHelpers.openVkPage(localContext) },
                        painter = painterResource(R.drawable.social_vk),
                        contentDescription = null
                    )
                }
            }

            if (onRestorePurchase != null)
                Button(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 16.dp),
                    onClick = { onRestorePurchase { viewModel.setPurchased(it) } }
                ) {
                    Text(stringResource(R.string.prefs_about_restore_purchases))
                }
        }
    }
}

@Composable
fun PurchaseStatusComponent(
    modifier: Modifier = Modifier,
    status: PurchaseStatus,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = modifier
    ) {
        Text(stringResource(R.string.prefs_about_purchase_caption))
        val textColor = if (status == PurchaseStatus.Purchased)
            MaterialTheme.colorScheme.onSurface
        else
            MaterialTheme.colorScheme.primary
        Text(
            modifier = Modifier
                .padding(start = 8.dp)
                .clickable(
                    enabled = onClick != null && status != PurchaseStatus.Purchased,
                    onClick = { onClick?.invoke() }
                ),
            color = textColor,
            text = when (status) {
                PurchaseStatus.Unknown -> "N/A"
                PurchaseStatus.Purchased -> stringResource(R.string.prefs_about_purchase_status_true)
                PurchaseStatus.NotPurchased -> stringResource(R.string.prefs_about_purchase_status_false)
            }
        )
    }
}
