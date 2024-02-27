package ru.alexeystarchikov.moneywallet.accountsWidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.MenuProvider
import androidx.lifecycle.lifecycleScope
import com.jaredrummler.android.colorpicker.ColorPickerDialog
import com.jaredrummler.android.colorpicker.ColorPickerDialogListener
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.databinding.AccountsBalanceWidgetConfigureBinding
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAccountsBalanceWidget
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Account
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class AccountsBalanceWidgetConfigureActivity : AppCompatActivity(), ColorPickerDialogListener,
    MenuProvider {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    private var mAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var mAccounts: List<AccountWithCurrency>
    private var myItemsListAdapter: ItemsListAdapter? = null
    private lateinit var binding: AccountsBalanceWidgetConfigureBinding

    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(
            AppLanguageHelper.changeLanguage(
                newBase ?: this.applicationContext
            )
        )
    }

    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        AppThemeHelper.changeTheme(this)

        // Set the result to CANCELED.  This will cause the widget host to cancel
        // out of the widget placement if the user presses the back button.
        setResult(RESULT_CANCELED)
        binding = AccountsBalanceWidgetConfigureBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setTitle(R.string.widget_accounts_title)
        addMenuProvider(this)

        // Find the widget id from the intent.
        mAppWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // If this activity was started with an intent without an app widget ID, finish with an error.
        if (mAppWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        updateView()
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_account_balance_widget, menu)
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        if (menuItem.itemId == R.id.save) {
            val context: Context = this@AccountsBalanceWidgetConfigureActivity
            val ids: MutableList<UUID> = ArrayList()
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
        } else if (menuItem.itemId == R.id.color) {
            val color = loadBackgroundColor(this, mAppWidgetId)
            ColorPickerDialog.newBuilder()
                .setShowAlphaSlider(true)
                .setColor(color)
                .show(this)
            return true
        }
        return false
    }

    override fun onColorSelected(dialogId: Int, color: Int) {
        binding.appwidgetList.setBackgroundColor(color)
        saveBackgroundColor(this, mAppWidgetId, color)
    }

    override fun onDialogDismissed(dialogId: Int) {}

    private fun updateView() {
        lifecycleScope.launch {
            mDatabase.accountRepo.allWithCurrency
                .collect { list ->
                    val accounts = list.toMutableList()
                    PreferencesHelper.reorderAccountList(
                        accounts,
                        this@AccountsBalanceWidgetConfigureActivity,
                        filterHidden = false
                    )
                    val showClosed = preferenceAccessor.showClosedAccounts
                    val items: MutableList<Item> = ArrayList()
                    val ids =
                        loadAccounts(this@AccountsBalanceWidgetConfigureActivity, mAppWidgetId)
                    mAccounts =
                        accounts.filter { showClosed || it.account.isOpen || ids.contains(it.account.id) }
                    var count = 0
                    for (account in mAccounts) {
                        var balance = account.account.balance
                        if (balance == null) {
                            balance = mDatabase.accountDao.getBalance(account.account.id)
                        }
                        val currency = account.currency
                        currency.setPreserveDecimals(preferenceAccessor.preserveDecimals)
                        val index = ids.indexOf(account.account.id)
                        items.add(
                            Item(
                                account.account,
                                currency.amountToText(balance),
                                index >= 0 || ids.isEmpty() && count++ < 3
                            )
                        )
                    }
                    myItemsListAdapter =
                        ItemsListAdapter(this@AccountsBalanceWidgetConfigureActivity, items)
                    binding.appwidgetList.adapter = myItemsListAdapter
                }
        }
        val color = loadBackgroundColor(this, mAppWidgetId)
        binding.appwidgetList.setBackgroundColor(color)
    }

    class Item internal constructor(
        val account: Account,
        val balance: String,
        var isChecked: Boolean
    ) {
        val name = account.name
    }

    internal class ViewHolder {
        var checkBox: CheckBox? = null
        var icon: ImageView? = null
        var text: TextView? = null
        var status: TextView? = null
        var balance: TextView? = null
    }

    class ItemsListAdapter internal constructor(
        private val context: Context,
        private val list: List<Item>
    ) : BaseAdapter() {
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
//                    val properties = hashMapOf(
//                            "Source" to "AccountsBalanceWidgetConfigureActivity account image",
//                            "Image size" to list[position].account.image?.size?.toString()
//                    )
//                    CrashesHelper.logError(e, properties, listOf(ErrorAttachmentLog.attachmentWithBinary(list[position].account.image, "image.dat", "application/octet-stream")))
                    viewHolder.icon!!.setImageResource(list[position].account.type.getImageResource())
                }
            } else {
                viewHolder.icon!!.setImageResource(list[position].account.type.getImageResource())
            }
            viewHolder.checkBox!!.isChecked = list[position].isChecked
            val itemStr = list[position].name
            viewHolder.text!!.text = itemStr
            viewHolder.status!!.visibility =
                if (list[position].account.isOpen) View.GONE else View.VISIBLE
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

        fun loadAccounts(context: Context, appWidgetId: Int): Array<UUID> {
            val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            val value = prefs.getString(PREF_PREFIX_KEY + appWidgetId, "")
            if (!value.isNullOrBlank()) {
                return value.split(",".toRegex())
                    .map { it.toUUID() }
                    .toTypedArray()
            }
            return emptyArray()
        }

        fun loadBackgroundColor(context: Context, appWidgetId: Int): Int {
            val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            return prefs.getInt(PREF_PREFIX_KEY + appWidgetId + COLOR_KEY, Color.WHITE)
        }

        fun saveAccounts(context: Context, appWidgetId: Int, ids: List<UUID>) {
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putString(PREF_PREFIX_KEY + appWidgetId, ids.joinToString(",") { it.asString() })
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
