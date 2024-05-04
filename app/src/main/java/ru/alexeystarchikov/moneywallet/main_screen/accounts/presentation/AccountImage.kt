package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel

@Composable
fun AccountImage(item: AccountUiModel, dbSize: Int = 64) {
    if (item.image?.isNotEmpty() == true) {
        val bitmap = decodeSampledBitmapFromResource(item.image!!, 100, 100).asImageBitmap()
        Image(
            modifier = Modifier.size(dbSize.dp),
            bitmap = bitmap,
            contentScale = ContentScale.Fit,
            contentDescription = null
        )
    } else {
        Image(
            modifier = Modifier.size(dbSize.dp),
            painter = painterResource(id = item.type.getImageResource()),
            contentScale = ContentScale.Fit,
            contentDescription = null
        )
    }
}
