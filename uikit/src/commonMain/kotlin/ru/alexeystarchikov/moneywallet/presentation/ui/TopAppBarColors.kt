package ru.alexeystarchikov.moneywallet.presentation.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun topAppBarColorsDefault() = TopAppBarDefaults.topAppBarColors(
    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 20 / 255f),
    titleContentColor = MaterialTheme.colorScheme.onSurface
)
