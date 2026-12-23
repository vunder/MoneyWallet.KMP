package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Start padding of a tree item at [level], 0 being a root */
fun Modifier.treeIndent(level: Int): Modifier = padding(start = (level * 16).dp)
