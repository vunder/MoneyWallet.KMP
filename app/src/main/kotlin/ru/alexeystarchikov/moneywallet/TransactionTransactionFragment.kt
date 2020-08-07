package ru.alexeystarchikov.moneywallet

import android.Manifest
import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.app.DatePickerDialog.OnDateSetListener
import android.app.TimePickerDialog
import android.app.TimePickerDialog.OnTimeSetListener
import android.content.Context
import android.content.DialogInterface
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.ContactsContract
import android.text.format.DateFormat
import android.view.*
import android.widget.*
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatAutoCompleteTextView
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import butterknife.*
import com.google.android.material.textfield.TextInputEditText
import com.hootsuite.nachos.NachoTextView
import com.hootsuite.nachos.terminator.ChipTerminatorHandler
import io.reactivex.android.schedulers.AndroidSchedulers
import ru.alexeystarchikov.moneywallet.Dialogs.*
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment.CategorySelectionDialogListener
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import java.math.BigDecimal
import java.util.*
import java.util.concurrent.TimeUnit

class TransactionTransactionFragment : TransactionFragmentBase() {
    @BindView(R.id.items_layout)
    lateinit var itemsLayout: LinearLayout

    @BindView(R.id.transaction_edit_date)
    lateinit var mDateTextView: TextView

    @BindView(R.id.transaction_edit_time)
    lateinit var mTimeTextView: TextView

    @BindView(R.id.transaction_edit_use_location)
    lateinit var mUseLocationSwitch: SwitchCompat

    @BindView(R.id.transaction_edit_memo)
    lateinit var mMemoEditText: TextInputEditText

    @BindView(R.id.transaction_edit_number)
    lateinit var mNumberEditText: TextInputEditText

    @BindView(R.id.transaction_edit_amount)
    lateinit var mAmountButton: Button

    @BindView(R.id.transaction_edit_account_header_balance)
    lateinit var mAccountBalanceTextView: TextView

    @BindView(R.id.transaction_edit_project)
    lateinit var mProjectButton: Button

    @BindView(R.id.transaction_edit_category)
    lateinit var mCategoryButton: Button

    @BindView(R.id.transaction_edit_receiver)
    lateinit var mReceiverButton: Button

    @BindView(R.id.transaction_edit_account)
    lateinit var mAccountButton: Button

    @BindView(R.id.transaction_edit_contact)
    lateinit var mContactTextView: AppCompatAutoCompleteTextView

    @BindView(R.id.transaction_edit_confirmation)
    lateinit var mConfirmedCheckBox: CheckBox

    @BindView(R.id.tags_text_view)
    lateinit var tagsTextView: NachoTextView

    @BindView(R.id.layout_tags)
    lateinit var tagsLayout: View

    private var tagsAdapter: ArrayAdapter<String>? = null
    private var mUnbinder: Unbinder? = null
    private var observer: LifecycleObserver? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (activity != null) {
            observer = LifecycleObserver(
                    requireActivity().activityResultRegistry,
                    ActivityResultCallback { allow: Boolean -> if (allow) createContactsAdapter() }
            )
            lifecycle.addObserver(observer!!)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.transactionLocation().removeObservers(viewLifecycleOwner)
        viewModel.editMode().removeObservers(viewLifecycleOwner)
        if (context != null) {
            if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                viewModel.transactionLocation().observe(viewLifecycleOwner, Observer { checked: Boolean? -> mUseLocationSwitch.isChecked = checked!! })
                viewModel.editMode().observe(viewLifecycleOwner, Observer { x: Boolean -> mUseLocationSwitch.visibility = if (x || viewModel.isScheduledMode) View.GONE else View.VISIBLE })
            } else {
                mUseLocationSwitch.visibility = View.GONE
            }
        }
    }

    private fun createContactsAdapter() {
        if (context == null) return
        val contactAdapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                contactList
        )
        mContactTextView.setAdapter(contactAdapter)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        setHasOptionsMenu(true)
        // Inflate the layout for this fragment
        val view = inflater.inflate(R.layout.fragment_transaction_transaction, container, false)
        mUnbinder = ButterKnife.bind(this, view)
        tagsLayout.visibility = if (viewModel.isScheduledMode) View.GONE else View.VISIBLE
        tagsTextView.addChipTerminator(',', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR)
        tagsTextView.addChipTerminator(';', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR)
        tagsTextView.addChipTerminator('\n', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR)
        tagsTextView.enableEditChipOnTouch(false, true)
        RxTextView.textChanges(tagsTextView)
                .debounce(Settings.SEARCH_DELAY.toLong(), TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .observeOn(AndroidSchedulers.mainThread())
                .filter { this@TransactionTransactionFragment::tagsTextView.isInitialized }
                .doOnNext {
                    for (tag in tagsTextView.chipValues) {
                        if (tagsAdapter!!.getPosition(tag) < 0) tagsAdapter!!.add(tag)
                    }
                    viewModel.tags = tagsTextView.chipValues
                }
                .subscribe()
        if (context != null) {
            tagsAdapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_dropdown_item_1line,
                    database.tagDao.allTags
            )
            tagsTextView.setAdapter<ArrayAdapter<String>>(tagsAdapter)
            //            tagsTextView.setChipTokenizer(new SpanChipTokenizer<ChipSpan>(
//                    getContext(),
//                    new ChipSpanChipCreator() {
//                        @Override
//                        public ChipSpan createChip(@NonNull Context context, @NonNull CharSequence text, Object data) {
//                            if (!updatingTags) {
//                                String tag = text.toString();
//                                if (tagsAdapter.getPosition(tag) >= 0)
//                                    tagsAdapter.remove(tag);
//                                mViewModel.addTag(tag);
//                            }
//                            return super.createChip(context, text, data);
//                        }
//                    },
//                    ChipSpan.class) {
//                @Override
//                public void deleteChip(Chip chip, Editable text) {
//                    if (!updatingTags) {
//                        String tag = chip.getText().toString();
//                        if (tagsAdapter.getPosition(tag) < 0)
//                            tagsAdapter.add(tag);
//                        mViewModel.removeTag(tag);
//                    }
//                    super.deleteChip(chip, text);
//                }
//            });
        }
        if (context != null && activity != null) {
            RxTextView.textChanges(mMemoEditText).distinctUntilChanged().doOnNext { memo: String? -> viewModel.setMemo(memo) }.subscribe()
            RxTextView.textChanges(mNumberEditText).distinctUntilChanged().doOnNext { numberText: String? -> viewModel.setNumber(numberText) }.subscribe()
            RxTextView.textChanges(mContactTextView)
                    .debounce(Settings.SEARCH_DELAY.toLong(), TimeUnit.MILLISECONDS)
                    .distinctUntilChanged()
                    .observeOn(AndroidSchedulers.mainThread())
                    .filter { this@TransactionTransactionFragment::mContactTextView.isInitialized }
                    .doOnNext { text: String? ->
                        if (mContactTextView.adapter == null) {
                            val hasContactsPermission = (ActivityCompat.checkSelfPermission(requireActivity(), Manifest.permission.READ_CONTACTS)
                                    == PackageManager.PERMISSION_GRANTED)
                            if (!hasContactsPermission) {
                                if (ActivityCompat.shouldShowRequestPermissionRationale(requireActivity(), Manifest.permission.READ_CONTACTS)) {
                                    AlertDialog.Builder(requireActivity())
                                            .setTitle(R.string.dialog_permissions_contacts_request_title)
                                            .setMessage(R.string.dialog_permissions_contacts_request_message)
                                            .setPositiveButton(R.string.dialog_permissions_request) { _: DialogInterface?, _: Int -> observer!!.requestContactPermission() }
                                            .setNegativeButton(R.string.dialog_permissions_deny, null)
                                            .show()
                                } else {
                                    observer!!.requestContactPermission()
                                }
                                return@doOnNext
                            }
                            createContactsAdapter()
                        }
                        viewModel.setContact(text)
                    }
                    .subscribe()
        }
        reorderFields()
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.date().observe(viewLifecycleOwner, Observer { date: Date -> updateDateTime(date) })
        viewModel.accountText().observe(viewLifecycleOwner, Observer { text: String? -> mAccountButton.text = text })
        viewModel.amountText().observe(viewLifecycleOwner, Observer { text: String? -> mAmountButton.text = text })
        viewModel.accountBalanceText().observe(viewLifecycleOwner, Observer { text: String? -> mAccountBalanceTextView.text = text })
        viewModel.categoryText().observe(viewLifecycleOwner, Observer { text: String? -> mCategoryButton.text = text })
        viewModel.receiverText().observe(viewLifecycleOwner, Observer { text: String? -> mReceiverButton.text = text })
        viewModel.projectText().observe(viewLifecycleOwner, Observer { text: String? -> mProjectButton.text = text })
        if (context != null) {
            if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                viewModel.transactionLocation().observe(viewLifecycleOwner, Observer { checked: Boolean? -> mUseLocationSwitch.isChecked = checked!! })
                viewModel.editMode().observe(viewLifecycleOwner, Observer { x: Boolean -> mUseLocationSwitch.visibility = if (x || viewModel.isScheduledMode) View.GONE else View.VISIBLE })
            } else {
                mUseLocationSwitch.visibility = View.GONE
            }
        }
        viewModel.memo().observe(viewLifecycleOwner, Observer { text: String? ->
            val oldText = if (mMemoEditText.text != null) mMemoEditText.text.toString() else null
            if (StringUtils.textChanged(text, oldText)) {
                mMemoEditText.setText(text)
            }
        })
        viewModel.number().observe(viewLifecycleOwner, Observer { text: String? ->
            val oldText = if (mNumberEditText.text != null) mNumberEditText.text.toString() else null
            if (StringUtils.textChanged(text, oldText)) {
                mNumberEditText.setText(text)
            }
        })
        viewModel.confirmed().observe(viewLifecycleOwner, Observer { checked: Boolean? -> mConfirmedCheckBox.isChecked = checked!! })
        viewModel.contact().observe(viewLifecycleOwner, Observer { text: String? ->
            val oldText = if (mContactTextView.text != null) mContactTextView.text.toString() else null
            if (StringUtils.textChanged(text, oldText)) {
                mContactTextView.setText(text)
            }
        })
        viewModel.tags().observe(viewLifecycleOwner, Observer { tags: List<String?> ->
            if (!tagsTextView.chipValues.toTypedArray().contentEquals(tags.toTypedArray())) {
                tagsTextView.setText(tags)
            }
        })
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_transaction_transaction, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.menu_reorder_fields && activity != null) {
            val reorderDialogFragment = TransactionFieldsReorderDialogFragment()
            reorderDialogFragment.setOnApplyListener { _: DialogInterface?, _: Int -> reorderFields() }
            reorderDialogFragment.show(requireActivity().supportFragmentManager, "ReorderFields")
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onDestroyView() {
        if (mUnbinder != null) {
            mUnbinder!!.unbind()
        }
        super.onDestroyView()
    }

    @OnClick(R.id.transaction_edit_date)
    fun dateClick() {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = viewModel.date
        if (context != null) {
            val datePickerDialog = DatePickerDialog(requireContext(),
                    OnDateSetListener { _: DatePicker?, year: Int, month: Int, dayOfMonth: Int ->
                        val calendar2 = Calendar.getInstance(Locale.getDefault())
                        calendar2.time = viewModel.date
                        calendar2[Calendar.YEAR] = year
                        calendar2[Calendar.MONTH] = month
                        calendar2[Calendar.DAY_OF_MONTH] = dayOfMonth
                        viewModel.date = calendar2.time
                    },
                    calendar[Calendar.YEAR], calendar[Calendar.MONTH], calendar[Calendar.DAY_OF_MONTH]
            )
            datePickerDialog.show()
        }
    }

    @OnClick(R.id.transaction_edit_time)
    fun timeClick() {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = viewModel.date
        val timePickerDialog = TimePickerDialog(context,
                OnTimeSetListener { _: TimePicker?, hourOfDay: Int, minute: Int ->
                    val calendar2 = Calendar.getInstance(Locale.getDefault())
                    calendar2.time = viewModel.date
                    calendar2[Calendar.HOUR_OF_DAY] = hourOfDay
                    calendar2[Calendar.MINUTE] = minute
                    viewModel.date = calendar2.time
                },
                calendar[Calendar.HOUR_OF_DAY], calendar[Calendar.MINUTE],
                DateFormat.is24HourFormat(context)
        )
        timePickerDialog.show()
    }

    @OnTouch(R.id.transaction_edit_date, R.id.transaction_edit_time)
    fun dateTimeTouch(v: TextView, event: MotionEvent): Boolean {
        val drawableLeft = 0
        //                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;
        val drawables = v.compoundDrawables
        return if (drawables.isNotEmpty() && event.action == MotionEvent.ACTION_UP) {
            if (event.x <= drawables[drawableLeft].bounds.width()) {
                v.callOnClick()
                true
            } else {
                v.performClick()
            }
        } else false
    }

    @OnClick(R.id.transaction_edit_amount)
    fun amountClick() {
        if (activity == null) return
        val category = viewModel.category
        val negative: Boolean
        val amount = viewModel.amount
        negative = if (amount == BigDecimal.ZERO) {
            category == null || !category.isIncome
        } else {
            amount < BigDecimal.ZERO
        }
        val dialog = AmountDialogFragment.newInstance(amount, viewModel.currency, negative)
        dialog.setAmountDialogListener { value: BigDecimal? -> viewModel.amount = value }
        dialog.show(requireActivity().supportFragmentManager, "AmountEditDialog")
    }

    @OnClick(R.id.transaction_edit_receiver)
    fun receiverClick() {
        if (activity == null) return
        val receiver = viewModel.receiver
        val location = viewModel.location
        val useLocationData = viewModel.transactionLocation()
        val useLocation = useLocationData.value != null && useLocationData.value!!
        val locateReceiver = !viewModel.isEditMode && useLocation
        val fragment = ReceiverSelectionDialogFragment.newInstance(
                receiver,
                locateReceiver,
                if (locateReceiver && location != null) location.latitude else null,
                if (locateReceiver && location != null) location.longitude else null
        )
        fragment.setOnReceiverSelectionDialogListener { value: Receiver? -> viewModel.receiver = value }
        fragment.show(requireActivity().supportFragmentManager, "Receiver")
    }

    @OnClick(R.id.transaction_edit_receiver_clear)
    fun clearReceiverClick() {
        viewModel.clearReceiver()
    }

    @OnClick(R.id.transaction_edit_account)
    fun accountClick() {
        AccountSelectionDialogFragment.select(parentFragmentManager, viewModel.account)
                .doOnSuccess { account: Account? -> viewModel.account = account }
                .subscribe()
    }

    @OnClick(R.id.transaction_edit_category)
    fun categoryClick() {
        if (viewModel.hasSplits()) {
            if (context != null) {
                AlertDialog.Builder(requireContext())
                        .setMessage(R.string.splits_reset_ask)
                        .setPositiveButton(R.string.dialog_yes) { _: DialogInterface?, _: Int -> selectCategory() }
                        .setNegativeButton(R.string.dialog_no, null)
                        .show()
            }
        } else {
            selectCategory()
        }
    }

    @OnClick(R.id.transaction_edit_category_clear)
    fun clearCategoryClick() {
        if (viewModel.hasSplits()) {
            if (context != null) {
                AlertDialog.Builder(requireContext())
                        .setMessage(R.string.splits_reset_ask)
                        .setPositiveButton(R.string.dialog_yes) { _: DialogInterface?, _: Int -> viewModel.clearCategory() }
                        .setNegativeButton(R.string.dialog_no, null)
                        .show()
            }
        } else {
            viewModel.clearCategory()
        }
    }

    @OnCheckedChanged(R.id.transaction_edit_use_location)
    fun locationChange(flag: Boolean) {
        viewModel.setTransactionLocation(flag)
    }

    @OnClick(R.id.transaction_edit_project)
    fun projectClick() {
        if (viewModel.hasSplits()) {
            if (context != null) {
                AlertDialog.Builder(requireContext())
                        .setMessage(R.string.splits_reset_ask)
                        .setPositiveButton(R.string.dialog_yes) { _: DialogInterface?, _: Int -> selectProject() }
                        .setNegativeButton(R.string.dialog_no, null)
                        .show()
            }
        } else {
            selectProject()
        }
    }

    @OnClick(R.id.transaction_edit_project_clear)
    fun clearProjectClick() {
        if (viewModel.hasSplits()) {
            if (context != null) {
                AlertDialog.Builder(requireContext())
                        .setMessage(R.string.splits_reset_ask)
                        .setPositiveButton(R.string.dialog_yes) { _: DialogInterface?, _: Int -> viewModel.clearProject() }
                        .setNegativeButton(R.string.dialog_no, null)
                        .show()
            }
        } else {
            viewModel.clearProject()
        }
    }

    @OnTouch(R.id.transaction_edit_number)
    fun generateNumberTouch(v: TextView, event: MotionEvent): Boolean {
        //final int DRAWABLE_LEFT = 0;
        //final int DRAWABLE_TOP = 1;
        val drawableRight = 2
        //final int DRAWABLE_BOTTOM = 3;
        if (event.action == MotionEvent.ACTION_UP) {
            if (event.rawX >= v.right - v.compoundDrawables[drawableRight].bounds.width()) {
                // your action here
                viewModel.generateNextNumber()
                return true
            }
        }
        return v.performClick()
    }

    @OnCheckedChanged(R.id.transaction_edit_confirmation)
    fun confirmationChange(state: Boolean) {
        viewModel.setConfirmed(state)
    }

    private fun selectCategory() {
        activity?.let {
            val fragment = CategorySelectionDialogFragment.newInstance(
                    viewModel.category,
                    viewModel.otherAccount,
                    true
            )
            fragment.setOnCategorySelectionDialogListener(object : CategorySelectionDialogListener {
                override fun onCategorySelected(category: Category?) {
                    viewModel.category = category
                }

                override fun onAccountSelected(account: Account?) {
                    viewModel.otherAccount = account
                }
            })
            fragment.show(it.supportFragmentManager, "Category")
        }
    }

    private fun selectProject() {
        if (activity != null) {
            val fragment = ProjectSelectionDialogFragment.newInstance(viewModel.project)
            fragment.setOnProjectSelectionDialogListener { project: Project? -> viewModel.project = project }
            fragment.show(requireActivity().supportFragmentManager, "Project")
        }
    }

    private val contactList: List<String>
        get() {
            val contacts: MutableList<String> = ArrayList()
            activity?.let {
                val cr = it.contentResolver
                cr.query(ContactsContract.Contacts.CONTENT_URI, null, null, null, null).use { cur ->
                    if ((cur?.count ?: 0) > 0) {
                        while (cur!!.moveToNext()) {
                            val name = cur.getString(cur.getColumnIndex(
                                    ContactsContract.Contacts.DISPLAY_NAME))
                            if (name != null) {
                                contacts.add(name)
                            }
                        }
                    }
                }
            }
            return contacts
        }

    private fun updateDateTime(date: Date) {
        val dateFormat = DateFormat.getDateFormat(activity)
        mDateTextView.text = dateFormat.format(date)
        val timeFormat = DateFormat.getTimeFormat(activity)
        mTimeTextView.text = timeFormat.format(date)
    }

    private fun reorderFields() {
        if (context != null) {
            val views: MutableList<View> = ArrayList(itemsLayout.childCount)
            for (i in 0 until itemsLayout.childCount) {
                val child = itemsLayout.getChildAt(i)
                if (child.tag != null) {
                    views.add(child)
                }
            }
            val orderPrefs = context?.getSharedPreferences(PreferencesHelper.TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE)
            for (i in views.indices) {
                val child = views[i]
                val field = child.tag.toString()
                val position = orderPrefs?.getInt(field, -1) ?: 0
                if (position >= 0) {
                    itemsLayout.removeView(child)
                    itemsLayout.addView(child, position)
                }
            }
        }
    }

    internal class LifecycleObserver(private val registry: ActivityResultRegistry, private val callback: ActivityResultCallback<Boolean>) : DefaultLifecycleObserver {
        private var permissionsLauncher: ActivityResultLauncher<String>? = null
        override fun onCreate(owner: LifecycleOwner) {
            permissionsLauncher = registry.register(this.javaClass.simpleName + ".ContactsPermission", owner, RequestPermission(), callback)
        }

        fun requestContactPermission() {
            permissionsLauncher!!.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    companion object {
        fun newInstance(): TransactionTransactionFragment {
            return TransactionTransactionFragment()
        }
    }
}