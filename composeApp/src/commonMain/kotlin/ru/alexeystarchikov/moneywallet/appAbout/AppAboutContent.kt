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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.about_author
import moneywallet.composeapp.generated.resources.about_icons_author
import moneywallet.composeapp.generated.resources.about_icons_by
import moneywallet.composeapp.generated.resources.about_user_guide
import moneywallet.composeapp.generated.resources.baseline_email_24
import moneywallet.composeapp.generated.resources.ic_icon
import moneywallet.composeapp.generated.resources.prefs_about
import moneywallet.composeapp.generated.resources.prefs_about_version
import moneywallet.composeapp.generated.resources.social_fb
import moneywallet.composeapp.generated.resources.social_vk
import moneywallet.composeapp.generated.resources.whats_new
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.presentation.BackNavigationButton
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault

@Composable
fun AppAboutContent(
    modifier: Modifier = Modifier,
    storeName: String,
    isRussian: Boolean,
    onSendEmail: () -> Unit = {},
    onSendIconAuthorEmail: () -> Unit = {},
    onOpenVkPage: () -> Unit = {},
    onOpenFbPage: () -> Unit = {},
    onOpenUserGuide: () -> Unit = {},
    onOpenWhatsNew: () -> Unit = {},
    onGoBack: (() -> Unit)? = null,
    titleModifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = LocalSnackbarHostState.current) },
        floatingActionButton = {
            FloatingActionButton(onClick = onSendEmail) {
                Icon(painterResource(Res.drawable.baseline_email_24), "")
            }
        },
        topBar = {
            if (onGoBack != null)
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = { Text(modifier = titleModifier, text = stringResource(Res.string.prefs_about)) },
                    navigationIcon = { BackNavigationButton(onClick = onGoBack) }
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
                        painter = painterResource(Res.drawable.ic_icon),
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
                                        localClipboardManager.setText(AnnotatedString(BuildKonfig.VERSION_NAME))
                                    }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                modifier = Modifier.padding(top = 9.dp),
                                text = stringResource(Res.string.prefs_about_version)
                            )
                            Text(
                                fontSize = 18.sp,
                                text = BuildKonfig.VERSION_NAME
                            )
                            Text(
                                fontSize = 12.sp,
                                text = buildAnnotatedString {
                                    append("Code is ")
                                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                                    append(BuildKonfig.VERSION_CODE.toString())
                                    pop()
                                }
                            )
                        }
                        Text(
                            modifier = Modifier
                                .padding(vertical = 4.dp)
                                .clickable { onOpenWhatsNew() },
                            fontWeight = FontWeight.Bold,
                            color = customColors.colorAccent,
                            text = stringResource(Res.string.whats_new)
                        )
                        Row {
                            Text(
                                style = MaterialTheme.typography.bodySmall,
                                text = "Build for: $storeName"
                            )
                        }
                        Text(
                            modifier = Modifier.padding(top = 8.dp),
                            fontSize = 12.sp,
//                        fontWeight = FontWeight.Thin,
                            fontFamily = FontFamily.Monospace,
                            text = BuildKonfig.AppCopyright
                        )
                        Text(
                            modifier = Modifier.padding(top = 8.dp),
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = customColors.colorAccent,
                            text = stringResource(Res.string.about_author)
                        )
                    }
                }

                // Icons
                Row(
                    modifier = Modifier.padding(top = 8.dp, start = 8.dp)
                ) {
                    Text(stringResource(Res.string.about_icons_by))
                    Text(
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .clickable { onSendIconAuthorEmail() },
                        fontWeight = FontWeight.Bold,
                        text = stringResource(Res.string.about_icons_author)
                    )
                }

                Text(
                    modifier = Modifier
                        .padding(top = 8.dp, start = 8.dp)
                        .clickable { onOpenUserGuide() },
                    fontWeight = FontWeight.Bold,
                    color = customColors.colorAccent,
                    text = stringResource(Res.string.about_user_guide)
                )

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
                                .clickable { onOpenVkPage() },
                            painter = painterResource(Res.drawable.social_vk),
                            contentDescription = null
                        )
                    else
                        Image(
                            modifier = Modifier
                                .size(80.dp)
                                .padding(end = 8.dp)
                                .clickable { onOpenFbPage() },
                            painter = painterResource(Res.drawable.social_fb),
                            contentDescription = null
                        )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewAppAboutEng() {
    CompositionLocalProvider(LocalSnackbarHostState provides remember { SnackbarHostState() }) {
        AppTheme(useDarkTheme = isSystemInDarkTheme()) {
            AppAboutContent(
                storeName = "simulator",
                isRussian = false,
                onGoBack = {}
            )
        }
    }
}

@Preview
@Composable
private fun PreviewAppAboutRus() {
    CompositionLocalProvider(LocalSnackbarHostState provides remember { SnackbarHostState() }) {
        AppTheme(useDarkTheme = isSystemInDarkTheme()) {
            AppAboutContent(
                storeName = "simulator",
                isRussian = true,
                onGoBack = {}
            )
        }
    }
}
