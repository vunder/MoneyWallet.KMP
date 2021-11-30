package ru.alexeystarchikov.moneywallet.accountsWidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import android.widget.RemoteViewsService.RemoteViewsFactory
import ru.alexeystarchikov.moneywallet.accounts.AccountDetailsActivity
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.util.*

class AccountsWidgetServiceFactory internal constructor(
    private val context: Context,
    intent: Intent
) : RemoteViewsFactory {
    private val accounts: MutableList<Account?> = ArrayList()
    private val currencies: MutableMap<UUID, Currency> = HashMap()
    private val appWidgetId: Int = intent.getIntExtra(
        AppWidgetManager.EXTRA_APPWIDGET_ID,
        AppWidgetManager.INVALID_APPWIDGET_ID
    )

    override fun onCreate() {
        // In onCreate() you set up any connections / cursors to your data source. Heavy lifting,
        // for example downloading or creating content etc, should be deferred to onDataSetChanged()
        // or getViewAt(). Taking more than 20 seconds in this call will result in an ANR.
    }

    override fun onDataSetChanged() {
        // Fetching JSON data from server and add them to records arraylist
        refreshList()
    }

    override fun onDestroy() {
        accounts.clear()
        currencies.clear()
    }

    override fun getCount(): Int = accounts.size

    // Given the position (index) of a WidgetItem in the array, use the item's text value in
    // combination with the app widget item XML file to construct a RemoteViews object.
    override fun getViewAt(position: Int): RemoteViews {
        // position will always range from 0 to getCount() - 1.
        // Construct a RemoteViews item based on the app widget item XML file, and set the
        // text based on the position.
        val rv = RemoteViews(context.packageName, R.layout.accounts_balance_widget_item)
        // feed row
        updateItem(rv, position)
        // end feed row

        // Next, set a fill-intent, which will be used to fill in the pending intent template
        // that is set on the collection view in ListViewWidgetProvider.
        val fillInIntent = Intent()
        fillInIntent.putUUID(AccountDetailsActivity.EXTRA_ACCOUNT_ID, accounts[position]!!.id)
        // Make it possible to distinguish the individual on-click
        // action of a given item
        rv.setOnClickFillInIntent(R.id.widget_item_layout, fillInIntent)

        // Return the RemoteViews object.
        return rv
    }

    override fun getLoadingView(): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.accounts_balance_widget_loading)
        //rv.setImageViewResource(R.id.image, R.drawable.account_type_card)
        return rv
    }

    override fun getViewTypeCount(): Int {
        return 1
    }

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = true

    private fun updateItem(remoteViews: RemoteViews, position: Int) {
        if (position < 0 || position >= accounts.size)
            return

        val account = accounts[position]
        if (account != null) {
            if (account.image != null) {
//                val bmp = BitmapFactory.decodeByteArray(account.image!!, 0, bytes.size)
                try {
                    val bmp = decodeSampledBitmapFromResource(account.image!!, 100, 100)
                    remoteViews.setImageViewBitmap(R.id.account_image, bmp)
                } catch (exception: Throwable) {
//                    val properties = mutableMapOf<String, String>()
//                    properties["Source"] = "AccountsWidgetServiceFactory updateItem"
//                    properties["Image size"] = account.image?.size?.toString() ?: ""
//                    properties["position"] = position.toString()
//                    CrashesHelper.logError(exception, properties, listOf(ErrorAttachmentLog.attachmentWithBinary(account.image, "image.dat", "application/octet-stream")))
                    remoteViews.setImageViewResource(
                        R.id.account_image,
                        account.type.getImageResource()
                    )
                }
            } else {
                remoteViews.setImageViewResource(
                    R.id.account_image,
                    account.type.getImageResource()
                )
            }
            remoteViews.setTextViewText(R.id.account_name, account.name)
            val currency = currencies[account.currencyId]
            currency?.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(context))
            val balance = account.balance ?: BigDecimal.ZERO
            remoteViews.setTextViewText(
                R.id.account_balance,
                currency?.amountToText(balance) ?: balance.toString()
            )
            //Open account details on click
            val intent = Intent(context, AccountDetailsActivity::class.java)
            val bundle = Bundle().apply {
                putUUID(AccountDetailsActivity.EXTRA_ACCOUNT_ID, account.id)
            }
            intent.putExtras(bundle)
            intent.data = Uri.parse(intent.toUri(Intent.URI_INTENT_SCHEME))
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
            )
            // Get the layout for the App Widget and attach an on-click listener to the button
            remoteViews.setOnClickPendingIntent(R.id.widget_item_layout, pendingIntent)
        }
    }

    private fun refreshList() {
        accounts.clear()
        currencies.clear()
        val db = MoneyWalletDatabase.createInstance(context)
        AccountsBalanceWidgetConfigureActivity.loadAccounts(context, appWidgetId)
            .mapNotNull { db.accountDao[it] }
            .forEach {
                accounts.add(it)
                currencies[it.currencyId] = db.currencyDao[it.currencyId]!!
            }
        db.close()
    }
}
