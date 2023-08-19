package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import ru.alexeystarchikov.moneywallet.R

class AccountWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            WidgetContent()
        }
    }

    @Preview
    @Composable
    private fun WidgetContent() {
        Row(
            modifier = GlanceModifier.fillMaxSize()
        ) {
            Image(
                modifier = GlanceModifier.size(64.dp),
                provider = ImageProvider(R.drawable.account_type_bankaccount),
                contentDescription = null
            )
            Column(
                modifier = GlanceModifier.fillMaxHeight().padding(start = 8.dp),
                verticalAlignment = Alignment.Vertical.Top,
                horizontalAlignment = Alignment.Horizontal.Start
            ) {
                Text(
                    style = TextStyle(fontSize = 18.sp),
                    text = "Account name"
                )
                Text(
                    style = TextStyle(fontSize = 11.sp),
                    text = "Credit card"
                )
                Text(
                    style = TextStyle(fontSize = 18.sp),
                    text = "$0.00"
                )
            }

            Column(
//                modifier = GlanceModifier.fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.End
            ) {
                Image(
                    modifier = GlanceModifier.size(64.dp),
                    provider = ImageProvider(R.drawable.ic_add_black_24dp),
                    contentDescription = null
                )
            }
        }
    }
}
