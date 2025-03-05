package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun WelcomeAndFileSelectStageContent(
    onUriSelected: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val launcher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri ->
            uri?.let { onUriSelected(it) }
        }
    Column(modifier = modifier) {
        Text(
            text = stringResource(id = R.string.prefs_database_import_from_csv_welcome_message),
            fontSize = 18.sp
        )
        Spacer(modifier = Modifier.size(16.dp))
        Button(
            onClick = { launcher.launch("text/*") },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(stringResource(id = R.string.prefs_database_import_from_csv_select_file))
        }
    }
}

@Preview
@Composable
private fun PreviewWelcomeAndFileSelectStageContent() {
    AppTheme {
        WelcomeAndFileSelectStageContent(onUriSelected = {})
    }
}
