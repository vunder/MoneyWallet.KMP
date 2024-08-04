package ru.alexeystarchikov.moneywallet.Reports

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.NavigableListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavController

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun ReportsScreen(
    navController: NavController,
    launchedFromWidget: Boolean
) {
    val navigator = rememberListDetailPaneScaffoldNavigator<Any>()

//    BackHandler(navigator.canNavigateBack()) {
//        navigator.navigateBack()
//    }
    NavigableListDetailPaneScaffold(
        modifier = Modifier.fillMaxSize(),
        navigator = navigator,
        listPane = {
            var counter by remember { mutableIntStateOf(0) }

            AnimatedPane {
            Column {
                Text("list $counter")
                Button(onClick = {
                    counter += 1
                    navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, counter)
                }) {
                    Text("second")
                }
                Button(onClick = {
                    counter += 1
                    navigator.navigateTo(ListDetailPaneScaffoldRole.Extra, counter)
                }) {
                    Text("third")
                }
            }
            }
        },
        detailPane = {
            AnimatedPane {
                Text("details ${navigator.currentDestination?.content}")
            }
        },
        extraPane = {
            AnimatedPane {
                Text("extra ${navigator.currentDestination?.content}")
            }
        }
    )
}