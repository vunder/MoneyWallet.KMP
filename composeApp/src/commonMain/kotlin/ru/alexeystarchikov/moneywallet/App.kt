package ru.alexeystarchikov.moneywallet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.Button
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.ui.tooling.preview.Preview

import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.compose_multiplatform
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.appAbout.AppAboutViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
@Preview
fun App() {
    AppTheme {
        val vm = koinViewModel<AppAboutViewModel>()
        var showContent by remember { mutableStateOf(false) }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row {
                Button(onClick = { showContent = !showContent }) {
                    Text("Click me!")
                }
                Button(onClick = { vm.sendEmail() }) {
                    Text("email")
                }
                Button(onClick = { vm.openVkPage() }) {
                    Text("url")
                }
            }
            AnimatedVisibility(showContent) {
                val greeting = remember { Greeting().greet() }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painterResource(Res.drawable.compose_multiplatform), null)
                    Text("Compose: $greeting")
                }
            }
        }
    }
}