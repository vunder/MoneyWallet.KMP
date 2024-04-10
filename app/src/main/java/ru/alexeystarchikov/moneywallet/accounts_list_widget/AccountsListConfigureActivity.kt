package ru.alexeystarchikov.moneywallet.accounts_list_widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.maxkeppeker.sheets.core.models.base.rememberUseCaseState
import com.maxkeppeler.sheets.color.ColorDialog
import com.maxkeppeler.sheets.color.models.ColorConfig
import com.maxkeppeler.sheets.color.models.ColorSelection
import com.maxkeppeler.sheets.color.models.ColorSelectionMode
import com.maxkeppeler.sheets.color.models.SingleColor
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts_list_widget.application.AccountsListWidgetViewModel
import ru.alexeystarchikov.moneywallet.accounts_list_widget.domain.AccountModel
import ru.alexeystarchikov.moneywallet.accounts_list_widget.presentation.AccountsListWidgetItem
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import java.math.BigDecimal
import java.util.UUID

class AccountsListConfigureActivity : ComposableActivityBase() {
    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var glanceId: GlanceId

    override fun onSettingContent(savedInstanceState: Bundle?) {
        super.onSettingContent(savedInstanceState)

        // Set the result to CANCELED.  This will cause the widget host to cancel
        // out of the widget placement if the user presses the back button.
        setResult(RESULT_CANCELED)

        // Find the widget id from the intent.
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // If this activity was started with an intent without an app widget ID, finish with an error.
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val manager = GlanceAppWidgetManager(this)
        glanceId = manager.getGlanceIdBy(appWidgetId)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun ScreenContent() {
//        val manager = GlanceAppWidgetManager(this)
//        val widget = AccountsListWidget()
//        val glanceIds = manager.getGlanceIds(widget.javaClass)
//        glanceIds.forEach { glanceId ->
//            glanceId.
//            widget.update(context, glanceId)
//        }

        val viewModel = viewModel<AccountsListWidgetViewModel>()
        var backgroundColor by remember { mutableStateOf(Color.Transparent) }
        val selectedItems = remember { mutableStateListOf<UUID>() }

        LaunchedEffect(Unit) {
            val preferences = AccountsListWidget().getAppWidgetState<Preferences>(
                this@AccountsListConfigureActivity,
                glanceId
            )
            preferences[AccountsListWidget.ACCOUNTS_LIST_KEY]?.let { json ->
                if (json.isNotBlank()) {
                    val accounts = Json.decodeFromString<List<AccountModel>>(json)
                    selectedItems.addAll(accounts.map { it.id.toUUID() })
                }
            }
            preferences[AccountsListWidget.BACKGROUND_COLOR_KEY]?.let { color ->
                backgroundColor = Color(color)
            }
        }
        val accounts by viewModel.accounts.collectAsState(initial = emptyList())

        val colorState = rememberUseCaseState(visible = false)
        ColorDialog(
            state = colorState,
            selection = ColorSelection(
                selectedColor = SingleColor(backgroundColor.toArgb()),
                onSelectColor = { backgroundColor = Color(it) },
                onSelectNone = { backgroundColor = Color.Transparent }
            ),
            config = ColorConfig(displayMode = ColorSelectionMode.CUSTOM)
        )

        Scaffold(
            topBar = {
                val coroutineScope = rememberCoroutineScope()
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = { Text(stringResource(id = R.string.widget_accounts_label)) },
                    actions = {
                        IconButton(onClick = { colorState.show() }) {
                            Icon(
                                Icons.Default.Colorize,
                                stringResource(id = R.string.widget_accounts_change_background_color)
                            )
                        }
                        IconButton(
                            enabled = selectedItems.isNotEmpty(),
                            onClick = {
                                coroutineScope.launch {
                                    updateAppWidgetState(
                                        this@AccountsListConfigureActivity,
                                        glanceId
                                    ) { preferences ->
                                        if (backgroundColor != Color.Transparent) {
                                            preferences[AccountsListWidget.BACKGROUND_COLOR_KEY] =
                                                backgroundColor.toArgb()
                                        } else {
                                            preferences.remove(AccountsListWidget.BACKGROUND_COLOR_KEY)
                                        }
                                        preferences[AccountsListWidget.ACCOUNTS_LIST_KEY] =
                                            Json.encodeToString(
                                                accounts
                                                    .filter { selectedItems.contains(it.account.id) }
                                                    .map {
                                                        AccountModel(
                                                            id = it.account.id.asString(),
                                                            name = it.account.name,
                                                            type = it.account.type,
                                                            imageData = it.account.image
                                                                ?.let { d -> Json.encodeToString(d) }
                                                                ?: "",
                                                            balance = it.currency.amountToText(
                                                                it.account.balance
                                                                    ?: BigDecimal.ZERO
                                                            )
                                                        )
                                                    }
                                            )
                                    }

                                    AccountsListWidget().update(
                                        this@AccountsListConfigureActivity,
                                        glanceId
                                    )

                                    val resultValue = Intent()
                                    resultValue.putExtra(
                                        AppWidgetManager.EXTRA_APPWIDGET_ID,
                                        appWidgetId
                                    )
                                    setResult(RESULT_OK, resultValue)
                                    finish()
                                }
                            }) {
                            Icon(Icons.Default.Save, stringResource(id = R.string.dialog_save))
                        }
                    }
                )
            }
        ) { contentPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .background(color = backgroundColor)
            ) {
                items(accounts) {
                    AccountsListWidgetItem(
                        account = it,
                        selected = selectedItems.contains(it.account.id),
                        onSelectionChange = { selected ->
                            if (selected)
                                selectedItems.add(it.account.id)
                            else
                                selectedItems.remove(it.account.id)
                        }
                    )
                }
            }
        }
    }
}
