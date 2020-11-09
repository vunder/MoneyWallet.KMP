package ru.alexeystarchikov.moneywallet.accountsWidget

import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.StringUtils.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper.changeTheme
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper.changeLanguage
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAccountsBalanceWidget
import androidx.appcompat.app.AppCompatActivity
import com.jaredrummler.android.colorpicker.ColorPickerDialogListener
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import javax.inject.Inject
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import android.os.Bundle
import ru.alexeystarchikov.moneywallet.dagger.App
import android.content.Intent
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import com.jaredrummler.android.colorpicker.ColorPickerDialog
import android.graphics.Color
import android.text.TextUtils
import android.view.*
import android.widget.*
import androidx.preference.PreferenceManager
import com.microsoft.appcenter.crashes.Crashes
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.AccountsBalanceWidgetConfigureBinding
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import java.util.*

class AccountsBalanceWidgetConfigureActivity : AppCompatActivity(), ColorPickerDialogListener {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private var mAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var mAccounts: List<Account>
    private var myItemsListAdapter: ItemsListAdapter? = null
    private lateinit var binding: AccountsBalanceWidgetConfigureBinding

    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as App).appComponent.inject(this)
        changeTheme(this)
        changeLanguage(this)

        // Set the result to CANCELED.  This will cause the widget host to cancel
        // out of the widget placement if the user presses the back button.
        setResult(RESULT_CANCELED)
        binding = AccountsBalanceWidgetConfigureBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setTitle(R.string.widget_accounts_title)

        // Find the widget id from the intent.
        mAppWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // If this activity was started with an intent without an app widget ID, finish with an error.
        if (mAppWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        updateView()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_account_balance_widget, menu)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.save) {
            val context: Context = this@AccountsBalanceWidgetConfigureActivity
            val ids: MutableList<Int> = ArrayList()
            for (i in 0 until myItemsListAdapter!!.count) {
                if (myItemsListAdapter!![i].isChecked) {
                    ids.add(myItemsListAdapter!![i].account.id)
                }
            }
            saveAccounts(this, mAppWidgetId, ids)

            // It is the responsibility of the configuration activity to update the app widget
//            AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
//            AccountsBalanceWidget.updateAppWidget(context, mDatabase, appWidgetManager, mAppWidgetId);
            updateAccountsBalanceWidget(context, mAppWidgetId)

            // Make sure we pass back the original appWidgetId
            val resultValue = Intent()
            resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId)
            setResult(RESULT_OK, resultValue)
            finish()
            return true
        } else if (item.itemId == R.id.color) {
            val color = loadBackgroundColor(this, mAppWidgetId)
            ColorPickerDialog.newBuilder()
                    .setShowAlphaSlider(true)
                    .setColor(color)
                    .show(this)
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onColorSelected(dialogId: Int, color: Int) {
        binding.appwidgetList.setBackgroundColor(color)
        saveBackgroundColor(this, mAppWidgetId, color)
    }

    override fun onDialogDismissed(dialogId: Int) {}

    private fun updateView() {
        mDatabase.accountDao.all.observe(this, { list ->
            PreferencesHelper.reorderAccountList(list, this)
            mAccounts = list
            val items: MutableList<Item> = ArrayList()
            val ids = loadAccounts(this, mAppWidgetId)
            Arrays.sort(ids)
            var count = 0
            for (account in mAccounts) {
                var balance = account.balance
                if (balance == null) {
                    balance = mDatabase.accountDao.getBalance(account.id)
                }
                val currency = mDatabase.currencyDao[account.currencyId]
                val preserveDecimals = PreferenceManager.getDefaultSharedPreferences(this@AccountsBalanceWidgetConfigureActivity).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
                currency?.setPreserveDecimals(preserveDecimals)
                val index = Arrays.binarySearch(ids, account.id)
                items.add(Item(account, currency!!.amountToText(balance), index >= 0 || ids.isEmpty() && count++ < 3))
            }
            myItemsListAdapter = ItemsListAdapter(this, items)
            binding.appwidgetList.adapter = myItemsListAdapter
        })
        val color = loadBackgroundColor(this, mAppWidgetId)
        binding.appwidgetList.setBackgroundColor(color)
    }

    class Item internal constructor(val account: Account, val balance: String, var isChecked: Boolean) {
        val name = account.name
    }

    internal class ViewHolder {
        var checkBox: CheckBox? = null
        var icon: ImageView? = null
        var text: TextView? = null
        var status: TextView? = null
        var balance: TextView? = null
    }

    class ItemsListAdapter internal constructor(private val context: Context, private val list: List<Item>) : BaseAdapter() {
        private var selectedCount = 0

        override fun getCount(): Int {
            return list.size
        }

        override fun getItem(position: Int): Any {
            return list[position]
        }

        operator fun get(position: Int): Item {
            return list[position]
        }

        override fun getItemId(position: Int): Long {
            return position.toLong()
        }

        fun isChecked(position: Int): Boolean {
            return list[position].isChecked
        }

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            var rowView = convertView

            // reuse views
            var viewHolder = ViewHolder()
            if (rowView == null) {
                val inflater = (context as Activity).layoutInflater
                rowView = inflater.inflate(R.layout.list_item_widget_account, parent, false)
                viewHolder.checkBox = rowView.findViewById(R.id.account_checkbox)
                viewHolder.icon = rowView.findViewById(R.id.account_image)
                viewHolder.text = rowView.findViewById(R.id.account_name)
                viewHolder.status = rowView.findViewById(R.id.account_closed)
                viewHolder.balance = rowView.findViewById(R.id.account_balance)
                rowView.tag = viewHolder
            } else {
                viewHolder = rowView.tag as ViewHolder
            }
            rowView?.setOnClickListener {
                val newState = !isChecked(position)
                list[position].isChecked = newState
                selectedCount = if (newState) selectedCount + 1 else selectedCount - 1
                notifyDataSetChanged()
            }
            val (_, _, _, _, _, _, image) = list[position].account
            if (image != null) {
//                Bitmap bmp = BitmapFactory.decodeByteArray(list.get(position).Account.getImage(), 0, account.getImage().length);
                try {
                    val bmp = decodeSampledBitmapFromResource(image, 100, 100)
                    viewHolder.icon!!.setImageBitmap(bmp)
                } catch (e: Exception) {
                    val properties = hashMapOf(
                            "Source" to "AccountsBalanceWidgetConfigureActivity account image",
                            "Image size" to list[position].account.image?.size?.toString()
                    )
                    Crashes.trackError(e, properties, listOf(ErrorAttachmentLog.attachmentWithBinary(list[position].account.image, "image.dat", "application/octet-stream")))
                    setDefaultImage(viewHolder.icon!!, list[position].account.type)
                }
            } else {
                setDefaultImage(viewHolder.icon!!, list[position].account.type)
            }
            viewHolder.checkBox!!.isChecked = list[position].isChecked
            val itemStr = list[position].name
            viewHolder.text!!.text = itemStr
            viewHolder.status!!.visibility = if (list[position].account.isOpen) View.GONE else View.VISIBLE
            val itemStr1 = list[position].balance
            viewHolder.balance!!.text = itemStr1
            viewHolder.checkBox!!.tag = position
            viewHolder.checkBox!!.setOnClickListener {
                val newState = !isChecked(position)
                list[position].isChecked = newState
                selectedCount = if (newState) selectedCount + 1 else selectedCount - 1
            }
            viewHolder.checkBox!!.isChecked = isChecked(position)
            return rowView!!
        }

        private fun setDefaultImage(imageView: ImageView, type: AccountType) {
            imageView.setImageResource(
                    when (type) {
                        AccountType.BankAccount -> R.drawable.account_type_bankaccount
                        AccountType.Cash -> R.drawable.account_type_cash
                        AccountType.Credit -> R.drawable.account_type_bankloan
                        AccountType.CreditCard, AccountType.DebitCard -> R.drawable.account_type_card
                        AccountType.Investments -> R.drawable.account_type_investments
                        AccountType.Loan -> R.drawable.account_type_loan
                        AccountType.Other -> R.drawable.account_type_other
                    }
            )
        }

        init {
            for (item in list) {
                if (item.isChecked) {
                    ++selectedCount
                }
            }
        }
    }

    companion object {
        private val PREFS_NAME = AccountsBalanceWidget::class.java.canonicalName
        private const val PREF_PREFIX_KEY = "accounts_"
        private const val COLOR_KEY = "_color"
        fun loadAccounts(context: Context, appWidgetId: Int): IntArray {
            val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            val value = prefs.getString(PREF_PREFIX_KEY + appWidgetId, "")
            if (!isEmpty(value)) {
                val values = value!!.split(",".toRegex()).toTypedArray()
                val ids = IntArray(values.size)
                for (i in values.indices) {
                    ids[i] = values[i].toInt()
                }
                return ids
            }
            return intArrayOf()
        }

        fun loadBackgroundColor(context: Context, appWidgetId: Int): Int {
            val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            return prefs.getInt(PREF_PREFIX_KEY + appWidgetId + COLOR_KEY, Color.WHITE)
        }

        fun saveAccounts(context: Context, appWidgetId: Int, ids: List<Int>) {
            val values = arrayOfNulls<String>(ids.size)
            for (i in ids.indices) {
                values[i] = ids[i].toString()
            }
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putString(PREF_PREFIX_KEY + appWidgetId, TextUtils.join(",", values))
                    .apply()
        }

        fun saveBackgroundColor(context: Context, appWidgetId: Int, color: Int) {
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putInt(PREF_PREFIX_KEY + appWidgetId + COLOR_KEY, color)
                    .apply()
        }

        fun deletePreferences(context: Context, appWidgetId: Int) {
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .remove(PREF_PREFIX_KEY + appWidgetId)
                    .remove(PREF_PREFIX_KEY + appWidgetId + COLOR_KEY)
                    .apply()
        }

        fun removePreferences(context: Context) {
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .clear()
                    .apply()
        }
    }
}
