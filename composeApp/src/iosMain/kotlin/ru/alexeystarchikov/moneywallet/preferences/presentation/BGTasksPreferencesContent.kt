package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import platform.BackgroundTasks.BGProcessingTaskRequest
import platform.BackgroundTasks.BGTaskRequest
import platform.BackgroundTasks.BGTaskScheduler
import platform.Foundation.NSDate
import platform.Foundation.NSUserDefaults
import platform.Foundation.dateWithTimeIntervalSince1970

@Composable
internal fun BGTasksPreferencesContent(modifier: Modifier = Modifier) {
    var nextRunText by remember { mutableStateOf("<no value>") }
    var nextBackupRunText by remember { mutableStateOf("<no value>") }
    LazyColumn(
        modifier = modifier.padding(16.dp),
    ) {
        item { Text("now - ${NSDate()}") }
        item { Text("Last run - ${getValue("appCoordinatorLastRun")}") }
        item { Text("Next run - $nextRunText") }
        item { BGTaskInfo("scheduledTransactions") }
        item { BGTaskInfo("backupTokenRefresh") }
        item { BGTaskInfo("databaseMaintenance") }
        item { BGTaskInfo("periodicSync") }
        item { Text("Next backup run - $nextBackupRunText") }
    }
    BGTaskScheduler.sharedScheduler.getPendingTaskRequestsWithCompletionHandler { requests ->
        requests
            ?.filterIsInstance<BGTaskRequest>()
            ?.firstOrNull { it.identifier == "ru.alexeystarchikov.moneywallet.app_refresh_coordinator" }
            ?.let { nextRunText = it.earliestBeginDate?.toString() ?: "[no date]" }
        requests
            ?.filterIsInstance<BGProcessingTaskRequest>()
            ?.firstOrNull { it.identifier == "ru.alexeystarchikov.moneywallet.database_backup" }
            ?.let { nextBackupRunText = it.earliestBeginDate?.toString() ?: "[no date]" }
    }
}

@Composable
private fun BGTaskInfo(task: String) {
    val key = "appRefresh.${task}DueAt"
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(text = task, style = MaterialTheme.typography.titleLarge)
        Text(getValue(key))
        Text(text = "Last run", style = MaterialTheme.typography.titleMedium)
        Text(getValue("$key.last-run"))
        Text(text = "Last failure - ${getFlag("$key.last-run-failure")}")
    }
}

private fun getValue(key: String): String {
    val value =
        NSUserDefaults.standardUserDefaults.objectForKey(key) as? Double ?: return "<no value>"
    return NSDate.dateWithTimeIntervalSince1970(value).toString()
}

private fun getFlag(key: String): Boolean =
    NSUserDefaults.standardUserDefaults.boolForKey(key)
