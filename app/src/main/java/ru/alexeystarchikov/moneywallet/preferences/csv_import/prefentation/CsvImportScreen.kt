package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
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

    Column(modifier = Modifier.fillMaxSize()) {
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
