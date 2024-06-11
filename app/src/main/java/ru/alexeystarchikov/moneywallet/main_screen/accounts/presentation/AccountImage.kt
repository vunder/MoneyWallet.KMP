package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResourceNullable
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel

@Composable
fun AccountImage(item: AccountUiModel, dbSize: Int = 64) {
    if (item.image?.isNotEmpty() == true) {
        val bitmap = try {
            decodeSampledBitmapFromResourceNullable(item.image!!, 100, 100)?.asImageBitmap()
        } catch (ex: Throwable) {
            CrashesHelper.logError(ex, mutableMapOf("source" to "AccountImage decode"), ErrorAttachmentLog.attachmentWithBinary(item.image, "account.img", "application/octet-stream"))
            null
        }
        if (bitmap != null)
            Image(
                modifier = Modifier.size(dbSize.dp),
                bitmap = bitmap,
                contentScale = ContentScale.Fit,
                contentDescription = null
            )
        else
            Image(
                modifier = Modifier.size(dbSize.dp),
                imageVector = Icons.Default.BrokenImage,
                contentDescription = "Account's image cannot be displayed",
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.error)
            )
    } else {
        Image(
            modifier = Modifier.size(dbSize.dp),
            painter = painterResource(id = item.type.getImageResource()),
            contentScale = ContentScale.Fit,
            contentDescription = null,
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
        )
    }
}
