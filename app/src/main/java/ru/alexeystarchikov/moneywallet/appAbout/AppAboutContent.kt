package ru.alexeystarchikov.moneywallet.appAbout

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.helpers.AppAboutHelpers
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppAboutContent(
    modifier: Modifier = Modifier,
    isProVersion: Boolean,
    purchaseStatus: PurchaseStatus,
    isRussian: Boolean,
    onRequestPurchase: () -> Unit,
    onRestorePurchase: () -> Unit,
    onGoBack: (() -> Unit)? = null
) {
    val localContext = LocalContext.current

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = {
                AppAboutHelpers.sendEmail(localContext, isProVersion)
            }) {
                Icon(Icons.Filled.Email, "")
            }
        },
        topBar = {
            if (onGoBack != null)
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = { Text(text = stringResource(id = R.string.prefs_about)) },
                    navigationIcon = {
                        IconButton(onClick = onGoBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                )
        },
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
                        val localClipboardManager = LocalClipboardManager.current
                        Column(
                            modifier = Modifier
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                    onClick = {
                                        // copy to clipboard
                                        localClipboardManager.setText(AnnotatedString(BuildConfig.VERSION_NAME))
                                    }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                modifier = Modifier.padding(top = 9.dp),
                                text = stringResource(R.string.prefs_about_version)
                            )
                            Text(
                                fontSize = 18.sp,
                                text = BuildConfig.VERSION_NAME
                            )
                        }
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
                PurchaseStatusComponent(
                    modifier = Modifier.padding(top = 8.dp, start = 8.dp),
                    status = purchaseStatus,
                    onClick = onRequestPurchase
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
                    if (isRussian)
                        Image(
                            modifier = Modifier
                                .size(80.dp)
                                .padding(end = 8.dp)
                                .clickable { AppAboutHelpers.openVkPage(localContext) },
                            painter = painterResource(R.drawable.social_vk),
                            contentDescription = null
                        )
                    else
                        Image(
                            modifier = Modifier
                                .size(80.dp)
                                .padding(end = 8.dp)
                                .clickable { AppAboutHelpers.openFbPage(localContext) },
                            painter = painterResource(R.drawable.social_fb),
                            contentDescription = null
                        )
                }
            }

            Button(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 16.dp),
                onClick = onRestorePurchase
            ) {
                Text(stringResource(R.string.prefs_about_restore_purchases))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewAppAbout() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AppAboutContent(
            isProVersion = true,
            purchaseStatus = PurchaseStatus.Purchased,
            isRussian = false,
            onRequestPurchase = {},
            onRestorePurchase = {},
            onGoBack = {}
        )
    }
}
