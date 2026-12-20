package ru.alexeystarchikov.moneywallet.whatsNew.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.whats_new
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.BackNavigationButton
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.whatsNew.domain.VersionNotes

@Composable
fun WhatsNewDialog(notes: List<VersionNotes>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.whats_new)) },
        text = { VersionNotesList(notes, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            TextButton(modifier = Modifier.testTag("whats-new-ok"), onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_ok))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewHistoryContent(notes: List<VersionNotes>, onGoBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(stringResource(Res.string.whats_new)) },
                navigationIcon = { BackNavigationButton(onClick = onGoBack) }
            )
        }
    ) { innerPadding ->
        VersionNotesList(
            notes,
            Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        )
    }
}

@Composable
private fun VersionNotesList(notes: List<VersionNotes>, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        notes.forEach {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = it.version, style = MaterialTheme.typography.titleMedium)
                Text(text = it.text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
@Preview
private fun PreviewWhatsNewDialog() {
    AppTheme {
        WhatsNewDialog(
            notes = listOf(
                VersionNotes("3.13", "New Dashboard:\n• savings rate"),
                VersionNotes("3.12", "Import accepts Excel (.xlsx)")
            ),
            onDismiss = {}
        )
    }
}
