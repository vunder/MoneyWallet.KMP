package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun BottomSheetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
        thickness = 2.dp
    )
    Spacer(Modifier.size(6.dp))
}