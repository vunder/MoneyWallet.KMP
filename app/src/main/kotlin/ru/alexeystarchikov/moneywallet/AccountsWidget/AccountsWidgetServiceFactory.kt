package ru.alexeystarchikov.moneywallet.AccountsWidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.RemoteViews
import android.widget.RemoteViewsService.RemoteViewsFactory
import androidx.preference.PreferenceManager
import ru.alexeystarchikov.moneywallet.Accounts.AccountDetailsActivity
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.util.*

class AccountsWidgetServiceFactory internal constructor(private val context: Context, intent: Intent) : RemoteViewsFactory {
    private val accounts: MutableList<Account?> = ArrayList()
    private val currencies: MutableMap<Int, Currency> = HashMap()
    private val appWidgetId: Int = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID)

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

    override fun getCount(): Int {
        return accounts.size
    }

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
        fillInIntent.putExtra(AccountDetailsActivity.EXTRA_ACCOUNT_ID, accounts[position]!!.id)
        // Make it possible to distinguish the individual on-click
        // action of a given item
        rv.setOnClickFillInIntent(R.id.widget_item_layout, fillInIntent)

        // Return the RemoteViews object.
        return rv
    }

    override fun getLoadingView(): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.accounts_balance_widget_loading)
        rv.setImageViewResource(R.id.image, R.drawable.appwidget_accounts_preview)
        return rv
    }

    override fun getViewTypeCount(): Int {
        return 1
    }

    override fun getItemId(position: Int): Long {
        return accounts[position]!!.id.toLong()
    }

    override fun hasStableIds(): Boolean {
        return true
    }

    private fun updateItem(remoteViews: RemoteViews, position: Int) {
        if (position < 0 || position >= accounts.size)
            return

        val account = accounts[position]
        if (account != null) {
            val currency = currencies[account.currencyId]
            val bytes = account.image
            if (bytes != null) {
//                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                val bmp = decodeSampledBitmapFromResource(bytes, 100, 100)
                remoteViews.setImageViewBitmap(R.id.account_image, bmp)
            } else {
                when (account.type) {
                    AccountType.BankAccount -> remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_bankaccount)
                    AccountType.Cash -> remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_cash)
                    AccountType.Credit -> remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_bankloan)
                    AccountType.CreditCard, AccountType.DebitCard -> remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_card)
                    AccountType.Investments -> remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_investments)
                    AccountType.Loan -> remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_loan)
                    AccountType.Other -> remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_other)
//                    else -> remoteViews.setImageViewResource(R.id.account_image, android.R.color.transparent)
                }
            }
            remoteViews.setTextViewText(R.id.account_name, account.name)
            if (currency != null) {
                val preserveDecimals = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
                currency.setPreserveDecimals(preserveDecimals)
            }
            var balance = account.balance
            if (balance == null) {
                balance = BigDecimal.ZERO
            }
            remoteViews.setTextViewText(
                    R.id.account_balance,
                    currency?.amountToText(balance) ?: balance.toString()
            )
            //Open account details on click
            val intent = Intent(context, AccountDetailsActivity::class.java)
            val bundle = Bundle().apply {
                putInt(AccountDetailsActivity.EXTRA_ACCOUNT_ID, account.id)
            }
            intent.putExtras(bundle)
            intent.data = Uri.parse(intent.toUri(Intent.URI_INTENT_SCHEME))
            val pendingIntent = PendingIntent.getActivity(context, 0, intent, 0)
            // Get the layout for the App Widget and attach an on-click listener to the button
            remoteViews.setOnClickPendingIntent(R.id.widget_item_layout, pendingIntent)
        }
    }

    private fun refreshList() {
        accounts.clear()
        currencies.clear()
        val db = MoneyWalletDatabase.createInstance(context)
        val accountIds = AccountsBalanceWidgetConfigureActivity.loadAccounts(context, appWidgetId)
        for (id in accountIds) {
            val account = db.accountDao[id]
            if (account != null)
                accounts.add(account)
        }
        for (account in accounts) {
            currencies[account!!.currencyId] = db.currencyDao[account.currencyId]!!
        }
        db.close()
    }
}
