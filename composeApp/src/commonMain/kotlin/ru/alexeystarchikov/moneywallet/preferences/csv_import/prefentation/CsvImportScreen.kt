package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.source
import org.koin.compose.viewmodel.koinViewModel
import io.github.vinceglb.filekit.extension
import kotlinx.io.buffered
import ru.alexeystarchikov.moneywallet.dataImport.isXlsxImportSupported
import ru.alexeystarchikov.moneywallet.dataImport.xlsxToCsv
import ru.alexeystarchikov.moneywallet.preferences.csv_import.application.CsvImportViewModel
import ru.alexeystarchikov.moneywallet.preferences.csv_import.domain.CsvImportConfigurationStep

@Composable
fun CsvImportScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit
) {
    val viewModel = koinViewModel<CsvImportViewModel>()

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

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        val localModifier = remember {
            Modifier
                .fillMaxWidth()
                .weight(1f)
        }

//        AnimatedVisibility(modifier = modifier,
//            visible = stage == CsvImportConfigurationStep.WelcomeAndFileSelect) {
//            val localContext = LocalContext.current
//            val snackbarHostState = LocalSnackbarHostState.current
//            val coroutineScope = rememberCoroutineScope()
//
//            WelcomeAndFileSelectStageContent(
//                onUriSelected = { uri ->
//                    try {
//                        localContext.contentResolver.openInputStream(uri).use { inputStream ->
//                            viewModel.inputStream = inputStream!!
//                        }
//                    } catch (e: Throwable) {
//                        if (e is FileNotFoundException) {
//                            coroutineScope.launch {
//                                snackbarHostState.showSnackbar(
//                                    "Cannot open file from uri: $uri",
//                                    duration = SnackbarDuration.Long
//                                )
//                            }
//                        } else {
//                            CrashesHelper.logError(e, "CsvImport.FileSelect")
//                        }
//                    }
//                })
//        }
//
//        AnimatedVisibility(modifier = modifier,visible = stage == CsvImportConfigurationStep.FileParameters) {
//            FileParametersStageScreen(viewModel, modifier)
//        }
//
//        AnimatedVisibility(modifier = modifier,visible = stage == CsvImportConfigurationStep.AccountSettings) {
//            AccountSettingsStageScreen(viewModel, modifier)
//        }
//
//        AnimatedVisibility(modifier = modifier,visible = stage == CsvImportConfigurationStep.ImportProgress) {
//            ImportProgressStageScreen(viewModel, modifier)
//        }

        when (stage) {
            CsvImportConfigurationStep.WelcomeAndFileSelect -> {
                val launcher = rememberFilePickerLauncher(
                    type = FileKitType.File(listOfNotNull("csv", "xlsx".takeIf { isXlsxImportSupported })),
                    mode = FileKitMode.Single
                ) { pickedFile ->
                    if (pickedFile != null) {
                        viewModel.inputStream = if (pickedFile.extension.equals("xlsx", ignoreCase = true))
                            xlsxToCsv(pickedFile.source().buffered())
                        else pickedFile.source()
                    }
                }

                WelcomeAndFileSelectStageContent(
                    modifier = localModifier,
                    onFileSelect = { launcher.launch() }
                )
            }

            CsvImportConfigurationStep.FileParameters ->
                FileParametersStageScreen(viewModel, localModifier)

            CsvImportConfigurationStep.AccountSettings ->
                AccountSettingsStageScreen(viewModel, localModifier)

            CsvImportConfigurationStep.ImportProgress ->
                ImportProgressStageScreen(viewModel, localModifier)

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
