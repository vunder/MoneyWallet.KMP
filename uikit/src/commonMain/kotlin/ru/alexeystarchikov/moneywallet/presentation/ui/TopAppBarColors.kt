package ru.alexeystarchikov.moneywallet.presentation.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable

@Composable
fun topAppBarColorsDefault() = TopAppBarDefaults.topAppBarColors(
    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 20 / 255f),
    titleContentColor = MaterialTheme.colorScheme.onSurface
)
