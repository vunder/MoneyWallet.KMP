package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import java.util.UUID

@Composable
fun ChangeProjectDialog(onSelected: (UUID) -> Unit) {
    Text("Change project")
}
