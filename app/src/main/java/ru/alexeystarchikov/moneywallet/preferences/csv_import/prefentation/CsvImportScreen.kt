package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import ru.alexeystarchikov.moneywallet.preferences.csvImport.CsvImportConfigurationStep
import ru.alexeystarchikov.moneywallet.preferences.csvImport.CsvImportViewModel

@Composable
fun CsvImportScreen(onBack: () -> Unit) {
    val viewModel = hiltViewModel<CsvImportViewModel>()

    val hasPrev by viewModel.hasPrev.collectAsState()
    val canPrev by viewModel.canDoPrev.collectAsState()
    val hasNext by viewModel.hasNext.collectAsState()
    val canNext by viewModel.canDoNext.collectAsState()
    val result by viewModel.results.collectAsState()
    val error by viewModel.errors.collectAsState()

    result?.let {
        ResultDialog(it, onBack)
    }
    if (error.isNotBlank()) {
        ErrorDialog(error, onBack)
    }

    val stage by viewModel.stage.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        val modifier = remember {
            Modifier
                .fillMaxWidth()
                .weight(1f)
        }
        when (stage) {
            CsvImportConfigurationStep.WelcomeAndFileSelect ->
                WelcomeAndFileSelectStageScreen(viewModel, modifier)

            CsvImportConfigurationStep.FileParameters ->
                FileParametersStageScreen(viewModel, modifier)

            CsvImportConfigurationStep.AccountSettings ->
                AccountSettingsStageScreen(viewModel, modifier)

            CsvImportConfigurationStep.ImportProgress ->
                ImportProgressStageScreen(viewModel, modifier)

            CsvImportConfigurationStep.Finish -> {}
        }

        BottomNavigation(
            hasBack = hasPrev,
            canGoBack = canPrev,
            onBack = viewModel::goBack,
            hasForward = hasNext,
            canGoForward = canNext,
            onForward = viewModel::goForward
        )
    }
}
