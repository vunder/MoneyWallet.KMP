package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.xml.sax.InputSource
import ru.alexeystarchikov.moneywallet.decrypt
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.encrypt
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper.fillContainer
import ru.alexeystarchikov.moneywallet.helpers.safeDelete
import ru.alexeystarchikov.moneywallet.models.Option
import java.io.StringReader
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
class TransactionPreferenceAccessorImpl(context: Context) : TransactionPreferenceAccessor {
    private val _preferences = PreferenceDataStoreFactory.create(
        migrations = listOf(
            SharedPreferencesMigration(
                produceSharedPreferences = { PreferenceManager.getDefaultSharedPreferences(context) },
                keysToMigrate = setOf(
                    PRESERVE_DECIMALS.name,
                    SHOW_TRANSACTION_TIME.name,
                    TRANSACTION_DATE_FORMAT.name,
                    TRANSACTION_AUTO_FILL.name,
                    AUTO_FILLING_FIELDS.name,
                    TRANSACTION_AUTO_CORRECT_AMOUNT.name,
                    USE_LOCATION_BY_DEFAULT.name,
                    ACTIVATE_RECEIVER_SEARCH.name,
                    ACTIVATE_CATEGORY_SEARCH.name,
                    ACTIVATE_PROJECT_SEARCH.name,
                    USE_CONTACTS.name,
                    AUTO_GENERATE_TRANSACTION_NUMBER.name,
                    GROUP_TRANSACTIONS.name,
                    TRANSACTION_TEMPLATE_FIELDS.name,

                    FILL_SPLIT_FROM_RECEIPT.name,
                    FNS_LK_LOGIN.name,
                    FNS_LK_PASSWORD.name
                )
            )
        ),
        produceFile = { context.preferencesDataStoreFile(TRANSACTION_PREFS_NAME) }
    )

    private val allFields = listOf(
        "DatePicker",
        "AmountTextBox",
        "CategorySelect",
        "ReceiverSelect",
        "AccountSelect",
        "ConfirmationAndLocation",
        "MemoEdit",
        "ProjectSelect",
        "NumberEdit",
        "ContactEdit",
        "TagsEdit"
    )
    private val _fieldsOrderPreferences = PreferenceDataStoreFactory.create(
        migrations = listOf(
            SharedPreferencesMigration(
                produceSharedPreferences = {
                    context.getSharedPreferences(
                        "TransactionFieldsOrder",
                        Context.MODE_PRIVATE
                    )
                },
                keysToMigrate = allFields.toSet()
            )
        ),
        produceFile = { context.preferencesDataStoreFile(FIELDS_ORDER_PREFS_NAME) }
    )

    override suspend fun backup(): List<Option> {
        // Transaction fields order
        val fieldsOrder = backupTransactionFieldsOrder()
        // Preferences
        val data = _preferences.data.first()
        return listOfNotNull(
            data[PRESERVE_DECIMALS]?.let {
                Option("application.preservedecimals", java.lang.Boolean.toString(it))
            },
            data[SHOW_TRANSACTION_TIME]?.let {
                Option("application.showtransactiontime", java.lang.Boolean.toString(it))
            },
            data[TRANSACTION_DATE_FORMAT]?.let {
                Option("application.transactiondateformat", it)
            },
            data[TRANSACTION_AUTO_FILL]?.let {
                Option("application.transactionautofill", java.lang.Boolean.toString(it))
            },
            data[AUTO_FILLING_FIELDS]?.let {
                Option(
                    "application.autofillingfields",
                    it.split(",").joinToString("&") { x -> "$x=True" })
            },
            data[TRANSACTION_AUTO_CORRECT_AMOUNT]?.let {
                Option(
                    "application.TRANSACTION_AUTO_CORRECT_AMOUNT",
                    java.lang.Boolean.toString(it)
                )
            },
            data[USE_LOCATION_BY_DEFAULT]?.let {
                Option("application.defaultlocationusage", java.lang.Boolean.toString(it))
            },
            data[ACTIVATE_RECEIVER_SEARCH]?.let {
                Option("application.activatereceiversearch", java.lang.Boolean.toString(it))
            },
            data[ACTIVATE_CATEGORY_SEARCH]?.let {
                Option("application.activatecategorysearch", java.lang.Boolean.toString(it))
            },
            data[ACTIVATE_PROJECT_SEARCH]?.let {
                Option("application.activateprojectsearch", java.lang.Boolean.toString(it))
            },
            data[USE_CONTACTS]?.let {
                Option("application.usecontacts", java.lang.Boolean.toString(it))
            },
            data[AUTO_GENERATE_TRANSACTION_NUMBER]?.let {
                Option("application.autogeneratetransactionnumber", java.lang.Boolean.toString(it))
            },
            data[GROUP_TRANSACTIONS]?.let {
                Option("application.grouptransactions", java.lang.Boolean.toString(it))
            },
            data[TRANSACTION_TEMPLATE_FIELDS]?.let {
                Option("application.transactiontemplatefields", it.toString())
            },

            data[FILL_SPLIT_FROM_RECEIPT]?.let {
                Option("application.fillsplitfromreceipt", java.lang.Boolean.toString(it))
            },
            data[FNS_LK_LOGIN]?.let {
                Option("application.fnslklogin", it)
            },
            data[FNS_LK_PASSWORD]?.let {
                Option("application.fnslkpassword", it)
            },

            fieldsOrder
        )
    }

    override suspend fun restore(options: List<Option>) {
        _preferences.edit { data ->
            options.firstOrNull { it.name == "application.preservedecimals" && !it.value.isNullOrBlank() }
                ?.let { data[PRESERVE_DECIMALS] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(PRESERVE_DECIMALS) }
            options.firstOrNull { it.name == "application.showtransactiontime" && !it.value.isNullOrBlank() }
                ?.let { data[SHOW_TRANSACTION_TIME] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(SHOW_TRANSACTION_TIME) }
            options.firstOrNull { it.name == "application.transactiondateformat" && !it.value.isNullOrBlank() }
                ?.let { data[TRANSACTION_DATE_FORMAT] = it.value!! }
                ?: run { data.safeDelete(TRANSACTION_DATE_FORMAT) }
            options.firstOrNull { it.name == "application.transactionautofill" && !it.value.isNullOrBlank() }
                ?.let { data[TRANSACTION_AUTO_FILL] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(TRANSACTION_AUTO_FILL) }
            options.firstOrNull { it.name == "application.autofillingfields" && !it.value.isNullOrBlank() }
                ?.let { o ->
                    data[AUTO_FILLING_FIELDS] = o.value!!
                        .split("&".toRegex())
                        .map { it.split("=".toRegex()) }
                        .filter { it.size > 1 && it.last() == "True" }
                        .joinToString(",") { it.first() }
                }
                ?: run { data.safeDelete(AUTO_FILLING_FIELDS) }
            options.firstOrNull { it.name == "application.TRANSACTION_AUTO_CORRECT_AMOUNT" && !it.value.isNullOrBlank() }
                ?.let {
                    data[TRANSACTION_AUTO_CORRECT_AMOUNT] = java.lang.Boolean.parseBoolean(it.value)
                }
                ?: run { data.safeDelete(TRANSACTION_AUTO_CORRECT_AMOUNT) }
            options.firstOrNull { it.name == "application.defaultlocationusage" && !it.value.isNullOrBlank() }
                ?.let { data[USE_LOCATION_BY_DEFAULT] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(USE_LOCATION_BY_DEFAULT) }
            options.firstOrNull { it.name == "application.activatereceiversearch" && !it.value.isNullOrBlank() }
                ?.let { data[ACTIVATE_RECEIVER_SEARCH] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(ACTIVATE_RECEIVER_SEARCH) }
            options.firstOrNull { it.name == "application.activatecategorysearch" && !it.value.isNullOrBlank() }
                ?.let { data[ACTIVATE_CATEGORY_SEARCH] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(ACTIVATE_CATEGORY_SEARCH) }
            options.firstOrNull { it.name == "application.activateprojectsearch" && !it.value.isNullOrBlank() }
                ?.let { data[ACTIVATE_PROJECT_SEARCH] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(ACTIVATE_PROJECT_SEARCH) }
            options.firstOrNull { it.name == "application.usecontacts" && !it.value.isNullOrBlank() }
                ?.let { data[USE_CONTACTS] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(USE_CONTACTS) }
            options.firstOrNull { it.name == "application.autogeneratetransactionnumber" && !it.value.isNullOrBlank() }
                ?.let {
                    data[AUTO_GENERATE_TRANSACTION_NUMBER] =
                        java.lang.Boolean.parseBoolean(it.value)
                }
                ?: run { data.safeDelete(AUTO_GENERATE_TRANSACTION_NUMBER) }
            options.firstOrNull { it.name == "application.grouptransactions" && !it.value.isNullOrBlank() }
                ?.let { data[GROUP_TRANSACTIONS] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(GROUP_TRANSACTIONS) }
            options.firstOrNull { it.name == "application.transactiontemplatefields" && !it.value.isNullOrBlank() }
                ?.let {
                    try {
                        data[TRANSACTION_TEMPLATE_FIELDS] = Integer.parseInt(it.value!!)
                    } catch (ex: Throwable) {
                        data.safeDelete(TRANSACTION_TEMPLATE_FIELDS)
                    }
                }
                ?: run { data.safeDelete(TRANSACTION_TEMPLATE_FIELDS) }

            options.firstOrNull { it.name == "application.fillsplitfromreceipt" && !it.value.isNullOrBlank() }
                ?.let { data[FILL_SPLIT_FROM_RECEIPT] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(FILL_SPLIT_FROM_RECEIPT) }
            options.firstOrNull { it.name == "application.fnslklogin" && !it.value.isNullOrBlank() }
                ?.let { data[FNS_LK_LOGIN] = it.value!! }
                ?: run { data.safeDelete(FNS_LK_LOGIN) }
            options.firstOrNull { it.name == "application.fnslkpassword" && !it.value.isNullOrBlank() }
                ?.let { data[FNS_LK_PASSWORD] = it.value!! }
                ?: run { data.safeDelete(FNS_LK_PASSWORD) }

            options.firstOrNull { it.name == "container_transactiobeditfieldsorder" && !it.value.isNullOrBlank() }
                ?.let { restoreTransactionFieldsOrder(it.value!!) }
                ?: run { _fieldsOrderPreferences.edit { it.clear() } }
        }
    }

    private suspend fun backupTransactionFieldsOrder(): Option? {
        val data = _fieldsOrderPreferences.data.first()
        val fieldsOrder = Option(name = "container_transactiobeditfieldsorder")
        val all = data.asMap()
        val count = all.size
        if (count > 0) {
            val builder = StringBuilder(
                "<?xml version=\"1.0\" encoding=\"utf-16\"?>" +
                        "<ArrayOfContainerValue xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">"
            )
            for (fieldName in all.keys) {
                fillContainer(
                    builder,
                    fieldName.name,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;int&gt;" + (data[fieldName] ?: 0) + "&lt;/int&gt;",
                    "System.Int32"
                )
            }
            builder.append("</ArrayOfContainerValue>")
            //
            fieldsOrder.value = builder.toString()
            return fieldsOrder
        }

        return null
    }

    private suspend fun restoreTransactionFieldsOrder(xmlString: String) {
        _fieldsOrderPreferences.edit { data ->
            val factory = DocumentBuilderFactory.newInstance()
            try {
                val builder = factory.newDocumentBuilder()
                val dom = builder.parse(InputSource(StringReader(xmlString)))
                val root = dom.documentElement
                val valueNodes = root.getElementsByTagName("ContainerValue")
                data.clear()
                for (i in 0 until valueNodes.length) {
                    val valueNode = valueNodes.item(i)
                    val subNodes = valueNode.childNodes
                    var fieldName: String? = ""
                    var fieldPosition = -1
                    for (j in 0 until subNodes.length) {
                        val childNode = subNodes.item(j)
                        val value = childNode.textContent
                        when (childNode.nodeName) {
                            "Name" -> fieldName = value
                            "Value" -> fieldPosition = extractIntFromXml(value)
                        }
                    }
                    if (!fieldName.isNullOrBlank() && fieldPosition >= 0) {
                        data[intPreferencesKey(fieldName)] = fieldPosition
                    }
                }
            } catch (e: Exception) {
                val properties = hashMapOf(
                    "Source" to "TransactionPreferenceAccessorImpl.restoreTransactionFieldsOrder",
                    "xmlString" to xmlString
                )
                CrashesHelper.logError(e, properties)
            }
        }
    }

    private fun extractIntFromXml(xmlString: String): Int {
        val factory = DocumentBuilderFactory.newInstance()
        return try {
            val builder = factory.newDocumentBuilder()
            val dom = builder.parse(InputSource(StringReader(xmlString)))
            val root = dom.documentElement
            root.textContent.toInt()
        } catch (e: Exception) {
            val properties = hashMapOf(
                "Source" to "TransactionPreferenceAccessorImpl.extractIntFromXml",
                "xmlString" to xmlString
            )
            CrashesHelper.logError(e, properties)
            -1
        }
    }

    override val isRussian: Boolean
        get() = Locale.getDefault().language == "ru" || Locale.getDefault().country == "ru"

    override suspend fun setPreserveDecimals(value: Boolean) {
        _preferences.edit { it[PRESERVE_DECIMALS] = value }
    }

    override val preserveDecimalsFlow = _preferences.data
        .map { it[PRESERVE_DECIMALS] ?: false }

    override suspend fun setShowTime(value: Boolean) {
        _preferences.edit { it[SHOW_TRANSACTION_TIME] = value }
    }

    override val showTimeFlow: Flow<Boolean> = _preferences.data
        .map { it[SHOW_TRANSACTION_TIME] ?: false }

    override suspend fun setDateFormat(value: String) {
        _preferences.edit { it[TRANSACTION_DATE_FORMAT] = value }
    }

    override val dateFormatFlow: Flow<String> = _preferences.data
        .map { it[TRANSACTION_DATE_FORMAT] ?: "dd/MM" }
        .map { it.replace('/', '.') }

    override val timeFormat: String = "HH:mm"

    override suspend fun setTransactionAutoFill(value: Boolean) {
        _preferences.edit { it[TRANSACTION_AUTO_FILL] = value }
    }

    override val transactionAutoFillFlow: Flow<Boolean> = _preferences.data
        .map { it[TRANSACTION_AUTO_FILL] ?: true }

    override suspend fun setAutoFillingFields(value: String?) {
        _preferences.edit {
            if (!value.isNullOrBlank())
                it[AUTO_FILLING_FIELDS] = value
            else
                it.safeDelete(AUTO_FILLING_FIELDS)
        }
    }

    override val autoFillingFieldsFlow: Flow<String?> = _preferences.data
        .map { it[AUTO_FILLING_FIELDS] }

    override suspend fun setAutoCorrectAmount(value: Boolean) {
        _preferences.edit { it[TRANSACTION_AUTO_CORRECT_AMOUNT] = value }
    }

    override val autoCorrectAmountFlow: Flow<Boolean> = _preferences.data
        .map { it[TRANSACTION_AUTO_CORRECT_AMOUNT] ?: true }

    override suspend fun setUseLocationByDefault(value: Boolean) {
        _preferences.edit { it[USE_LOCATION_BY_DEFAULT] = value }
    }

    override val useLocationByDefaultFlow: Flow<Boolean> = _preferences.data
        .map { it[USE_LOCATION_BY_DEFAULT] ?: true }

    override suspend fun setActivateReceiverSearch(value: Boolean) {
        _preferences.edit { it[ACTIVATE_RECEIVER_SEARCH] = value }
    }

    override val activateReceiverSearchFlow: Flow<Boolean> = _preferences.data
        .map { it[ACTIVATE_RECEIVER_SEARCH] ?: true }

    override suspend fun setActivateCategorySearch(value: Boolean) {
        _preferences.edit { it[ACTIVATE_CATEGORY_SEARCH] = value }
    }

    override val activateCategorySearchFlow: Flow<Boolean> = _preferences.data
        .map { it[ACTIVATE_CATEGORY_SEARCH] ?: true }

    override suspend fun setActivateProjectSearch(value: Boolean) {
        _preferences.edit { it[ACTIVATE_PROJECT_SEARCH] = value }
    }

    override val activateProjectSearchFlow: Flow<Boolean> = _preferences.data
        .map { it[ACTIVATE_PROJECT_SEARCH] ?: true }

    override suspend fun setUseContacts(value: Boolean) {
        _preferences.edit { it[USE_CONTACTS] = value }
    }

    override val useContactsFlow: Flow<Boolean> = _preferences.data
        .map { it[USE_CONTACTS] ?: true }

    override suspend fun setGenerateTransactionNumber(value: Boolean) {
        _preferences.edit { it[AUTO_GENERATE_TRANSACTION_NUMBER] = value }
    }

    override val generateTransactionNumberFlow: Flow<Boolean> = _preferences.data
        .map { it[AUTO_GENERATE_TRANSACTION_NUMBER] ?: false }

    override suspend fun setTransactionTemplateFields(value: TransactionTemplateFields) {
        _preferences.edit {
            if (value.value == TransactionTemplateFields.all.value)
                it.safeDelete(TRANSACTION_TEMPLATE_FIELDS)
            else
                it[TRANSACTION_TEMPLATE_FIELDS] = value.value
        }
    }

    override val transactionTemplateFieldsFlow: Flow<TransactionTemplateFields> = _preferences.data
        .map { it[TRANSACTION_TEMPLATE_FIELDS] }
        .map { it?.let { x -> TransactionTemplateFields(x) } ?: TransactionTemplateFields.all }

    override suspend fun setFieldsOrder(value: List<String>) {
        _fieldsOrderPreferences.edit { data ->
            value.forEachIndexed { index, s ->
                data[intPreferencesKey(s)] = index
            }
        }
    }

    override val fieldsOrderFlow: Flow<List<String>> = _fieldsOrderPreferences.data
        .map { data ->
            val newList = allFields.toMutableList()
            allFields.forEach {
                val position = data[intPreferencesKey(it)] ?: -1
                if (position > -1) {
                    newList.add(position, newList.removeAt(newList.indexOf(it)))
                }
            }
            newList.toList()
        }

    override suspend fun setGroupTransactions(value: Boolean) {
        _preferences.edit { it[GROUP_TRANSACTIONS] = value }
    }

    override val groupTransactionsFlow: Flow<Boolean> = _preferences.data
        .map { it[GROUP_TRANSACTIONS] ?: false }

    override suspend fun setFillSplitsFromReceipt(value: Boolean) {
        _preferences.edit { it[FILL_SPLIT_FROM_RECEIPT] = value }
    }

    override val fillSplitsFromReceiptFlow: Flow<Boolean> = _preferences.data
        .map { it[FILL_SPLIT_FROM_RECEIPT] ?: false }

    override suspend fun setFnsLogin(value: String?) {
        _preferences.edit {
            if (value.isNullOrBlank())
                it.safeDelete(FNS_LK_LOGIN)
            else
                it[FNS_LK_LOGIN] = value.encrypt()
        }
    }

    override val fnsLoginFlow: Flow<String?> = _preferences.data
        .map { it[FNS_LK_LOGIN]?.decrypt() }

    override suspend fun setFnsPassword(value: String?) {
        _preferences.edit {
            if (value.isNullOrBlank())
                it.safeDelete(FNS_LK_PASSWORD)
            else
                it[FNS_LK_PASSWORD] = value.encrypt()
        }
    }

    override val fnsPasswordFlow: Flow<String?> = _preferences.data
        .map { it[FNS_LK_PASSWORD]?.decrypt() }

    private companion object {
        val PRESERVE_DECIMALS = booleanPreferencesKey("preserve_decimals")
        val SHOW_TRANSACTION_TIME = booleanPreferencesKey("show_transaction_time")
        val TRANSACTION_DATE_FORMAT = stringPreferencesKey("transaction_date_format")
        val TRANSACTION_AUTO_FILL = booleanPreferencesKey("transaction_auto_fill")
        val AUTO_FILLING_FIELDS = stringPreferencesKey("auto_filling_fields")
        val TRANSACTION_AUTO_CORRECT_AMOUNT = booleanPreferencesKey("auto_correct_amount")
        val USE_LOCATION_BY_DEFAULT = booleanPreferencesKey("default_location_usage")
        val ACTIVATE_RECEIVER_SEARCH = booleanPreferencesKey("activate_receiver_search")
        val ACTIVATE_CATEGORY_SEARCH = booleanPreferencesKey("activate_category_search")
        val ACTIVATE_PROJECT_SEARCH = booleanPreferencesKey("activate_project_search")
        val USE_CONTACTS = booleanPreferencesKey("use_contacts")
        val AUTO_GENERATE_TRANSACTION_NUMBER =
            booleanPreferencesKey("auto_generate_transaction_number")
        val GROUP_TRANSACTIONS = booleanPreferencesKey("group_transactions")
        val TRANSACTION_TEMPLATE_FIELDS = intPreferencesKey("transaction_template_fields")

        val FILL_SPLIT_FROM_RECEIPT = booleanPreferencesKey("scan_fill_split")
        val FNS_LK_LOGIN = stringPreferencesKey("fns_lk_login")
        val FNS_LK_PASSWORD = stringPreferencesKey("fns_lk_password")

        const val TRANSACTION_PREFS_NAME = "TransactionPreferences"
        const val FIELDS_ORDER_PREFS_NAME = "TransactionFieldsOrder"
    }
}
