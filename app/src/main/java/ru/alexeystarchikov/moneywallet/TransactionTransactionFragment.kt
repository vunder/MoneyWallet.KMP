package ru.alexeystarchikov.moneywallet

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.DialogInterface
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.ContactsContract
import android.text.format.DateFormat
import android.view.*
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.hootsuite.nachos.terminator.ChipTerminatorHandler
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.databinding.FragmentTransactionTransactionBinding
import ru.alexeystarchikov.moneywallet.dialogs.*
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment.CategorySelectionDialogListener
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.removeLineBreaks
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import ru.alexeystarchikov.moneywallet.viewModels.TransactionEditViewModel
import java.math.BigDecimal
import java.util.*

class TransactionTransactionFragment : TransactionFragmentBase(), MenuProvider {
    private var _binding: FragmentTransactionTransactionBinding? = null
    private val binding get() = _binding!!
    private var tagsAdapter: ArrayAdapter<String>? = null
    private val contactsPermissionObserver =
        registerForActivityResult(RequestPermission()) { allow ->
            if (allow) createContactsAdapter()
        }

    override fun onResume() {
        super.onResume()
        viewModel.transactionLocation().removeObservers(viewLifecycleOwner)
        viewModel.editMode().removeObservers(viewLifecycleOwner)

        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            viewModel.transactionLocation().observe(
                viewLifecycleOwner
            ) { checked: Boolean? ->
                binding.confirmationAndLocationField.useLocation.isChecked = checked!!
            }
            viewModel.editMode().observe(
                viewLifecycleOwner
            ) { x: Boolean ->
                binding.confirmationAndLocationField.useLocation.visibility =
                    if (x || viewModel.isScheduledMode) View.GONE else View.VISIBLE
            }
        } else {
            binding.confirmationAndLocationField.useLocation.visibility = View.GONE
        }
    }

    private fun createContactsAdapter() {
        if (context == null) return
        val contactAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            contactList
        )
        binding.contactField.contact.setAdapter(contactAdapter)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionTransactionBinding.inflate(inflater, container, false)
        // Inflate the layout for this fragment
        binding.dateTimeField.date.setOnClickListener { dateClick() }
        binding.dateTimeField.time.setOnClickListener { timeClick() }
        binding.dateTimeField.date.setOnTouchListener { v, e -> dateTimeTouch(v as TextView, e) }
        binding.dateTimeField.time.setOnTouchListener { v, e -> dateTimeTouch(v as TextView, e) }
        binding.amountField.amount.setOnClickListener { amountClick() }
        binding.receiverField.receiver.setOnClickListener { receiverClick() }
        binding.receiverField.receiverClear.setOnClickListener { viewModel.clearReceiver() }
        binding.accountField.account.setOnClickListener { accountClick() }
        binding.categoryField.category.setOnClickListener { categoryClick() }
        binding.categoryField.categoryClear.setOnClickListener { clearCategoryClick() }
        binding.confirmationAndLocationField.useLocation.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setTransactionLocation(
                isChecked
            )
        }
        binding.confirmationAndLocationField.confirmation.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setConfirmed(
                isChecked
            )
        }
        binding.projectField.project.setOnClickListener { projectClick() }
        binding.projectField.projectClear.setOnClickListener { clearProjectClick() }
        binding.numberField.number.setOnTouchListener { v, e ->
            generateNumberTouch(
                v as TextView,
                e
            )
        }
        binding.tagsField.layoutTags.visibility =
            if (viewModel.isScheduledMode) View.GONE else View.VISIBLE
        with(binding.tagsField.tagsTextView) {
            addChipTerminator(',', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR)
            addChipTerminator(';', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR)
            addChipTerminator('\n', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR)
            enableEditChipOnTouch(false, true)
            setOnFocusChangeListener { _, focus -> if (!focus) _binding?.tagsField?.tagsTextView?.chipifyAllUnterminatedTokens() } // binding can be null when closing page with focused Tags
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.tagsField.tagsTextView.textChangesFlow()
                    .debounce(Settings.SEARCH_DELAY)
                    .distinctUntilChanged()
                    .filter { _binding != null }
                    .collectLatest {
                        for (tag in binding.tagsField.tagsTextView.chipValues) {
                            if (tagsAdapter!!.getPosition(tag) < 0) tagsAdapter!!.add(tag)
                        }
                        viewModel.tags = binding.tagsField.tagsTextView.chipValues
                    }
            }
        }
        tagsAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            database.tagDao.allTags
        )
        binding.tagsField.tagsTextView.setAdapter<ArrayAdapter<String>>(tagsAdapter)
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

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.memoField.memo.textChangesFlow()
                    .distinctUntilChanged()
                    .map { it.removeLineBreaks() }
                    .collectLatest { viewModel.setMemo(it) }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.numberField.number.textChangesFlow()
                    .distinctUntilChanged()
                    .collectLatest { viewModel.setNumber(it) }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.contactField.contact.textChangesFlow()
                    .debounce(Settings.SEARCH_DELAY)
                    .distinctUntilChanged()
//                .drop(1)
                    .filter { _binding != null }
                    .collectLatest {
                        if (PreferenceManager.getDefaultSharedPreferences(requireActivity())
                                .getBoolean(
                                    "use_contacts",
                                    false
                                ) && binding.contactField.contact.adapter == null
                        ) {
                            val hasContactsPermission = (ActivityCompat.checkSelfPermission(
                                requireActivity(),
                                Manifest.permission.READ_CONTACTS
                            )
                                    == PackageManager.PERMISSION_GRANTED)
                            if (!hasContactsPermission) {
                                if (ActivityCompat.shouldShowRequestPermissionRationale(
                                        requireActivity(),
                                        Manifest.permission.READ_CONTACTS
                                    )
                                ) {
                                    AlertDialog.Builder(requireActivity())
                                        .setTitle(R.string.dialog_permissions_contacts_request_title)
                                        .setMessage(R.string.dialog_permissions_contacts_request_message)
                                        .setPositiveButton(R.string.dialog_permissions_request) { _: DialogInterface?, _: Int ->
                                            contactsPermissionObserver.launch(
                                                Manifest.permission.READ_CONTACTS
                                            )
                                        }
                                        .setNegativeButton(R.string.dialog_permissions_deny, null)
                                        .setNeutralButton(R.string.dialog_permissions_never_ask) { _, _ ->
                                            PreferenceManager.getDefaultSharedPreferences(
                                                requireActivity()
                                            ).edit().putBoolean("use_contacts", false).apply()
                                        }
                                        .show()
                                } else {
                                    contactsPermissionObserver.launch(Manifest.permission.READ_CONTACTS)
                                }
                            }
                            createContactsAdapter()
                        }
                        viewModel.setContact(it)
                    }
            }
        }
        reorderFields()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
        requireActivity().supportFragmentManager.addOnBackStackChangedListener {
            val count = requireActivity().supportFragmentManager.backStackEntryCount
            if (count > 0) {
                requireActivity().removeMenuProvider(this)
            } else {
                requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
            }
        }

        viewModel.date().observe(viewLifecycleOwner) { updateDateTime(it) }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.categoryFlow.collect {
                    binding.categoryField.category.text = when (it) {
                        is TransactionEditViewModel.CategoryData.Category -> it.value.fullName
                        is TransactionEditViewModel.CategoryData.Transfer -> String.format(
                            "[%s]",
                            it.account.name
                        )

                        is TransactionEditViewModel.CategoryData.Splits -> getString(R.string.SplitText)
                        else -> getString(R.string.EmptyText)
                    }
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.accountFlow.collect { binding.accountField.account.text = it?.name }
            }
        }
        val accountCurrency = viewModel.currencyFlow.onEach {
            it.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(requireContext()))
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(
                    accountCurrency,
                    viewModel.accountFlow.filterNotNull()
                ) { currency, account ->
                    binding.accountField.accountHeaderBalance.text =
                        currency.amountToText(account.balance!!)
                }.collectLatest { }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(accountCurrency, viewModel.amountFlow) { currency, amount ->
                    binding.amountField.amount.text = currency.amountToText(amount)
                }.collectLatest { }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.receiverFlow.collect {
                    binding.receiverField.receiver.text = it?.name ?: getString(R.string.EmptyText)
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.projectFlow.collect {
                    binding.projectField.project.text = when (it) {
                        is TransactionEditViewModel.ProjectData.Project -> it.value.fullName
                        is TransactionEditViewModel.ProjectData.Splits -> getString(R.string.SplitText)
                        else -> getString(R.string.EmptyText)
                    }
                }
            }
        }

        viewModel.memo().observe(viewLifecycleOwner) { text: String? ->
            val oldText = binding.memoField.memo.text?.toString()
            if (text != oldText) {
                binding.memoField.memo.setText(text)
            }
        }
        viewModel.number().observe(viewLifecycleOwner) { text: String? ->
            val oldText = binding.numberField.number.text?.toString()
            if (text != oldText) {
                binding.numberField.number.setText(text)
            }
        }
        viewModel.confirmed().observe(
            viewLifecycleOwner
        ) { checked: Boolean? ->
            binding.confirmationAndLocationField.confirmation.isChecked = checked!!
        }
        viewModel.contact().observe(viewLifecycleOwner) { text: String? ->
            val oldText = binding.contactField.contact.text?.toString()
            if (text != oldText) {
                binding.contactField.contact.setText(text)
            }
        }
        viewModel.tags().observe(viewLifecycleOwner) { tags: List<String?> ->
            if (!binding.tagsField.tagsTextView.chipValues.toTypedArray()
                    .contentEquals(tags.toTypedArray())
            ) {
                binding.tagsField.tagsTextView.setText(tags)
            }
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_transaction_transaction, menu)
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        if (menuItem.itemId == R.id.menu_reorder_fields && activity != null) {
            val reorderDialogFragment = TransactionFieldsReorderDialogFragment()
            reorderDialogFragment.setOnApplyListener { _: DialogInterface?, _: Int -> reorderFields() }
            reorderDialogFragment.show(requireActivity().supportFragmentManager, "ReorderFields")
        }
        return false
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onDestroy() {
        super.onDestroy()
        contactsPermissionObserver.unregister()
    }

    private fun dateClick() {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = viewModel.date

        MaterialDatePicker.Builder.datePicker()
            .setInputMode(MaterialDatePicker.INPUT_MODE_CALENDAR)
            .setSelection(viewModel.date.time)
            .build()
            .apply {
                addOnPositiveButtonClickListener { dateInMillis ->
                    val newCalendar = Calendar.getInstance(Locale.getDefault())
                    newCalendar.timeInMillis = dateInMillis
                    calendar[Calendar.YEAR] = newCalendar[Calendar.YEAR]
                    calendar[Calendar.MONTH] = newCalendar[Calendar.MONTH]
                    calendar[Calendar.DATE] = newCalendar[Calendar.DATE]
                    viewModel.date = calendar.time
                }
            }.show(requireActivity().supportFragmentManager, "TransactionDatePicker")
    }

    private fun timeClick() {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = viewModel.date
        val usesSystem24HFormat = DateFormat.is24HourFormat(requireContext())
        val timeFormat = if (usesSystem24HFormat) TimeFormat.CLOCK_24H else TimeFormat.CLOCK_12H

        MaterialTimePicker.Builder()
            .setInputMode(MaterialTimePicker.INPUT_MODE_CLOCK)
            .setTimeFormat(timeFormat)
            .setHour(calendar[Calendar.HOUR_OF_DAY])
            .setMinute(calendar[Calendar.MINUTE])
            .build()
            .apply {
                addOnPositiveButtonClickListener {
                    calendar[Calendar.HOUR_OF_DAY] = this.hour
                    calendar[Calendar.MINUTE] = this.minute
                    viewModel.date = calendar.time
                }
            }.show(requireActivity().supportFragmentManager, "TransactionTimePicker")
    }

    private fun dateTimeTouch(v: TextView, event: MotionEvent): Boolean {
        val drawableLeft = 0
        //                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;
        val drawables = v.compoundDrawables
        return if (drawables.isNotEmpty() && event.action == MotionEvent.ACTION_UP) {
            if (event.x <= (drawables[drawableLeft]?.bounds?.width() ?: 0)) {
                v.callOnClick()
                true
            } else {
                v.performClick()
            }
        } else false
    }

    private fun amountClick() {
        if (activity == null) return
        val category = viewModel.category
        val negative: Boolean
        val amount = viewModel.amount
        negative = if (amount.compareTo(BigDecimal.ZERO) == 0) {
            category == null || !category.isIncome
        } else {
            amount < BigDecimal.ZERO
        }
        lifecycleScope.launch {
            viewModel.currencyFlow
                .take(1)
                .collect { currency ->
                    currency.setPreserveDecimals(
                        PreferencesHelper.getPreserveDecimals(requireContext())
                    )
                    val dialog = AmountDialogFragment.newInstance(amount, currency, negative)
                    dialog.setAmountDialogListener { viewModel.amount = it }
                    dialog.show(requireActivity().supportFragmentManager, "AmountEditDialog")
                }
        }
    }

    private fun receiverClick() {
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
        fragment.setOnReceiverSelectionDialogListener {
            viewModel.setReceiver(it, requireContext())
        }
        fragment.show(requireActivity().supportFragmentManager, "Receiver")
    }

    private fun accountClick() {
        lifecycleScope.launch {
            AccountSelectionDialogFragment.select(parentFragmentManager, viewModel.account)
                .collect { viewModel.account = it }
        }
    }

    private fun categoryClick() {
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

    private fun clearCategoryClick() {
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

    private fun projectClick() {
        if (viewModel.hasSplits()) {
            AlertDialog.Builder(requireContext())
                .setMessage(R.string.splits_reset_ask)
                .setPositiveButton(R.string.dialog_yes) { _: DialogInterface?, _: Int -> selectProject() }
                .setNegativeButton(R.string.dialog_no, null)
                .show()
        } else {
            selectProject()
        }
    }

    private fun clearProjectClick() {
        if (viewModel.hasSplits()) {
            AlertDialog.Builder(requireContext())
                .setMessage(R.string.splits_reset_ask)
                .setPositiveButton(R.string.dialog_yes) { _: DialogInterface?, _: Int -> viewModel.clearProject() }
                .setNegativeButton(R.string.dialog_no, null)
                .show()
        } else {
            viewModel.clearProject()
        }
    }

    private fun generateNumberTouch(v: TextView, event: MotionEvent): Boolean {
        //final int DRAWABLE_LEFT = 0;
        //final int DRAWABLE_TOP = 1;
        val drawableRight = 2
        //final int DRAWABLE_BOTTOM = 3;
        if (event.action == MotionEvent.ACTION_UP) {
            if (event.rawX >= v.right - (v.compoundDrawables[drawableRight]?.bounds?.width()
                    ?: 0)
            ) {
                // your action here
                viewModel.generateNextNumber()
                return true
            }
        }
        return v.performClick()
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
                    viewModel.setCategory(category, requireContext())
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
            fragment.setOnProjectSelectionDialogListener { project: Project? ->
                viewModel.project = project
            }
            fragment.show(requireActivity().supportFragmentManager, "Project")
        }
    }

    private val contactList: List<String>
        get() {
            val contacts: MutableList<String> = ArrayList()
            activity?.let {
                try {
                    val cr = it.contentResolver
                    cr.query(ContactsContract.Contacts.CONTENT_URI, null, null, null, null)
                        .use { cur ->
                            val colIndex =
                                cur?.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME) ?: -1
                            if ((cur?.count ?: 0) > 0 && colIndex >= 0) {
                                while (cur!!.moveToNext()) {
                                    cur.getString(colIndex)?.let { name ->
                                        contacts.add(name)
                                    }
                                }
                            }
                        }
                } catch (_: Exception) {

                }
            }
            return contacts
        }

    private fun updateDateTime(date: Date) {
        val dateFormat = DateFormat.getDateFormat(activity)
        binding.dateTimeField.date.text = dateFormat.format(date)
        val timeFormat = DateFormat.getTimeFormat(activity)
        binding.dateTimeField.time.text = timeFormat.format(date)
    }

    private fun reorderFields() {
        if (context != null) {
            val views: MutableList<View> = ArrayList(binding.itemsLayout.childCount)
            for (i in 0 until binding.itemsLayout.childCount) {
                val child = binding.itemsLayout.getChildAt(i)
                if (child.tag != null) {
                    views.add(child)
                }
            }
            val orderPrefs = context?.getSharedPreferences(
                PreferencesHelper.TRANSACTION_FIELDS_ORDER_CONTAINER,
                Context.MODE_PRIVATE
            )
            for (i in views.indices) {
                val child = views[i]
                val field = child.tag.toString()
                val position = orderPrefs?.getInt(field, -1) ?: 0
                if (position >= 0) {
                    binding.itemsLayout.removeView(child)
                    binding.itemsLayout.addView(child, position)
                }
            }
        }
    }

    companion object {
        fun newInstance(): TransactionTransactionFragment {
            return TransactionTransactionFragment()
        }
    }
}
