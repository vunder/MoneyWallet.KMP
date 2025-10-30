package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_select_file
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_welcome_message
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun WelcomeAndFileSelectStageContent(
    onFileSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(Res.string.prefs_database_import_from_csv_welcome_message),
            fontSize = 18.sp
        )
        Spacer(modifier = Modifier.size(16.dp))
        Button(
            onClick = onFileSelect,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(stringResource(Res.string.prefs_database_import_from_csv_select_file))
        }
    }
}

@Preview
@Composable
private fun PreviewWelcomeAndFileSelectStageContent() {
    AppTheme {
        WelcomeAndFileSelectStageContent(onFileSelect = {})
    }
}
